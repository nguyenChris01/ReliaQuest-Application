package com.reliaquest.api.service.impl;

import com.reliaquest.api.exception.NotFoundException;
import com.reliaquest.api.exception.ServiceException;
import com.reliaquest.api.model.CreateEmployeeRequest;
import com.reliaquest.api.model.Employee;
import com.reliaquest.api.model.ServerResponse;
import com.reliaquest.api.model.ServerSingleResponse;
import com.reliaquest.api.service.IEmployeeService;
import java.util.*;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
@Slf4j
public class EmployeeServiceImpl implements IEmployeeService {

    private static final String REFERENCE_URL = "http://localhost:8112/api/v1/employee";
    private final RestTemplate restTemplate;

    public EmployeeServiceImpl() {
        this.restTemplate = new RestTemplate();
    }

    EmployeeServiceImpl(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @Override
    public List<Employee> getAllEmployees() {
        log.debug("Fetching all employees (enforcing non-empty)");

        ServerResponse<Employee> responseBody = fetchServerResponse();
        if (responseBody == null
                || responseBody.getData() == null
                || responseBody.getData().isEmpty()) {
            log.warn("Upstream returned empty or missing employee data");
            throw new ServiceException("No employees returned from upstream");
        }

        return responseBody.getData();
    }

    @Override
    public List<Employee> getEmployeesByNameSearch(String employeeName) {
        ServerResponse<Employee> responseBody = fetchServerResponse();
        List<Employee> employees = (responseBody == null || responseBody.getData() == null)
                ? Collections.emptyList()
                : responseBody.getData();

        if (employeeName == null || employeeName.trim().isEmpty()) {
            return employees;
        }

        String employee = employeeName.trim().toLowerCase();
        List<Employee> results = employees.stream()
                .filter(Objects::nonNull)
                .filter(e -> e.getName() != null && e.getName().toLowerCase().contains(employee))
                .collect(Collectors.toList());

        if (results.isEmpty()) {
            log.warn("No employees found matching '{}'", employeeName);
            throw new NotFoundException("Employee not found");
        }

        return results;
    }

    @Override
    public Employee getEmployeeById(UUID id) {
        String GET_EMPLOYEE_BY_ID = REFERENCE_URL + "/" + id;
        log.debug("Fetching employee by id {} from {}", id, GET_EMPLOYEE_BY_ID);

        ResponseEntity<ServerSingleResponse<Employee>> response = restTemplate.exchange(
                GET_EMPLOYEE_BY_ID,
                HttpMethod.GET,
                null,
                new ParameterizedTypeReference<ServerSingleResponse<Employee>>() {});

        if (!response.getStatusCode().is2xxSuccessful()) {
            log.warn("Upstream returned non-success status for id {}: {}", id, response.getStatusCode());
            throw new ServiceException("Upstream returned non-success status: " + response.getStatusCode());
        }

        ServerSingleResponse<Employee> body = response.getBody();
        if (body == null || body.getData() == null) {
            log.warn("Employee with id {} not found (empty body)", id);
            throw new NotFoundException("Employee not found");
        }

        return body.getData();
    }

    @Override
    public Integer getHighestSalaryOfEmployees() {
        ServerResponse<Employee> responseBody = fetchServerResponse();
        List<Employee> employees = (responseBody == null || responseBody.getData() == null)
                ? Collections.emptyList()
                : responseBody.getData();

        if (employees.isEmpty()) {
            log.warn("No employees returned when computing highest salary");
            throw new ServiceException("No employees returned from upstream");
        }

        OptionalInt highestSalary = employees.stream()
                .filter(Objects::nonNull)
                .map(Employee::getSalary)
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .max();

        if (highestSalary.isEmpty()) {
            log.warn("No valid salary values found among employees");
            throw new ServiceException("No salary values available");
        }

        return highestSalary.getAsInt();
    }

    @Override
    public List<String> getTopTenHighestEarningEmployeeNames() {
        ServerResponse<Employee> responseBody = fetchServerResponse();
        List<Employee> employees = (responseBody == null || responseBody.getData() == null)
                ? Collections.emptyList()
                : responseBody.getData();

        if (employees.isEmpty()) {
            log.warn("No employees returned when computing top earners");
            throw new NotFoundException("No employees returned from upstream");
        }

        return employees.stream()
                .filter(Objects::nonNull)
                .filter(e -> e.getSalary() != null && e.getName() != null)
                .sorted(Comparator.comparing(Employee::getSalary).reversed())
                .limit(10)
                .map(Employee::getName)
                .collect(Collectors.toList());
    }

    @Override
    public Employee createEmployee(CreateEmployeeRequest input) {
        log.debug("Creating new employee at {}", REFERENCE_URL);
        HttpEntity<CreateEmployeeRequest> request = new HttpEntity<>(input);
        ResponseEntity<ServerSingleResponse<Employee>> response = restTemplate.exchange(
                REFERENCE_URL,
                HttpMethod.POST,
                request,
                new ParameterizedTypeReference<ServerSingleResponse<Employee>>() {});

        if (!response.getStatusCode().is2xxSuccessful()) {
            log.warn("Upstream returned non-success status for create: {}", response.getStatusCode());
            throw new ServiceException("Upstream returned non-success status: " + response.getStatusCode());
        }

        ServerSingleResponse<Employee> body = response.getBody();
        if (body == null || body.getData() == null) {
            log.warn("Upstream returned empty body on create");
            throw new ServiceException("Upstream returned empty body on create");
        }

        return body.getData();
    }

    @Override
    public String deleteEmployeeById(UUID id) {
        log.debug("Deleting employee by id {} at {}", id, REFERENCE_URL);

        Employee employee = getEmployeeById(id);

        Map<String, String> body = Collections.singletonMap("name", employee.getName());
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, String>> request = new HttpEntity<>(body, headers);

        ResponseEntity<ServerSingleResponse<Boolean>> response = restTemplate.exchange(
                REFERENCE_URL,
                HttpMethod.DELETE,
                request,
                new ParameterizedTypeReference<ServerSingleResponse<Boolean>>() {});

        ServerSingleResponse<Boolean> respBody = response.getBody();
        if (respBody == null) {
            log.warn("Upstream returned empty body for delete id {}", id);
            throw new ServiceException("Upstream returned empty body for delete");
        }

        Boolean deleted = respBody.getData();
        if (Boolean.TRUE.equals(deleted)) {
            return String.format("Deleted employee '%s'", employee.getName());
        }

        log.debug("Upstream returned false (not deleted) for id {}", id);
        throw new NotFoundException("Employee not found");
    }

    private ServerResponse<Employee> fetchServerResponse() {
        log.debug("Performing server request to {}", REFERENCE_URL);
        ResponseEntity<ServerResponse<Employee>> response = restTemplate.exchange(
                REFERENCE_URL, HttpMethod.GET, null, new ParameterizedTypeReference<ServerResponse<Employee>>() {});

        if (!response.getStatusCode().is2xxSuccessful()) {
            log.warn("Upstream returned non-success status: {}", response.getStatusCode());
            throw new ServiceException("Upstream returned non-success status: " + response.getStatusCode());
        }

        return response.getBody();
    }
}
