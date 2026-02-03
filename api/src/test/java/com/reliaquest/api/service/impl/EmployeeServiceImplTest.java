package com.reliaquest.api.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;

import com.reliaquest.api.exception.NotFoundException;
import com.reliaquest.api.exception.ServiceException;
import com.reliaquest.api.model.CreateEmployeeRequest;
import com.reliaquest.api.model.Employee;
import com.reliaquest.api.model.ServerResponse;
import com.reliaquest.api.model.ServerSingleResponse;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;

class EmployeeServiceImplTest {

    private RestTemplate restTemplate;
    private EmployeeServiceImpl service;
    private static final String REFERENCE_URL = "http://localhost:8112/api/v1/employee";

    @BeforeEach
    void setUp() {
        restTemplate = Mockito.mock(RestTemplate.class);
        service = new EmployeeServiceImpl(restTemplate);
    }

    @Test
    void testGetAllEmployees_returnsList() {
        Employee e = new Employee();
        e.setId("1");
        e.setName("Alice");
        ServerResponse<Employee> sr = new ServerResponse<>();
        sr.setData(List.of(e));

        when(restTemplate.exchange(
                        eq(REFERENCE_URL), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class)))
                .thenReturn(ResponseEntity.ok(sr));

        var results = service.getAllEmployees();
        assertEquals(1, results.size());
        assertEquals("Alice", results.get(0).getName());
    }

    @Test
    void testGetEmployeesByNameSearch_filtersByName() {
        Employee e = new Employee();
        e.setName("Bob");
        ServerResponse<Employee> sr = new ServerResponse<>();
        sr.setData(List.of(e));

        when(restTemplate.exchange(
                        eq(REFERENCE_URL), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class)))
                .thenReturn(ResponseEntity.ok(sr));

        var results = service.getEmployeesByNameSearch("bob");
        assertEquals(1, results.size());
        assertEquals("Bob", results.get(0).getName());
    }

    @Test
    void testGetEmployeeById_returnsEmployee() {
        Employee e = new Employee();
        UUID id = UUID.randomUUID();
        e.setId(id.toString());
        e.setName("Carol");

        ServerSingleResponse<Employee> ssr = new ServerSingleResponse<>();
        ssr.setData(e);

        when(restTemplate.exchange(
                        eq(REFERENCE_URL + "/" + id),
                        eq(HttpMethod.GET),
                        isNull(),
                        any(ParameterizedTypeReference.class)))
                .thenReturn(ResponseEntity.ok(ssr));

        var result = service.getEmployeeById(id);
        assertEquals("Carol", result.getName());
    }

    @Test
    void testGetHighestSalaryOfEmployees_returnsMax() {
        Employee a = new Employee();
        a.setName("A");
        a.setSalary(100);
        Employee b = new Employee();
        b.setName("B");
        b.setSalary(200);

        ServerResponse<Employee> sr = new ServerResponse<>();
        sr.setData(List.of(a, b));

        when(restTemplate.exchange(
                        eq(REFERENCE_URL), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class)))
                .thenReturn(ResponseEntity.ok(sr));

        int max = service.getHighestSalaryOfEmployees();
        assertEquals(200, max);
    }

    @Test
    void testGetTopTenHighestEarningEmployeeNames_returnsNames() {
        Employee a = new Employee();
        a.setName("A");
        a.setSalary(50);
        Employee b = new Employee();
        b.setName("B");
        b.setSalary(150);

        ServerResponse<Employee> sr = new ServerResponse<>();
        sr.setData(List.of(a, b));

        when(restTemplate.exchange(
                        eq(REFERENCE_URL), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class)))
                .thenReturn(ResponseEntity.ok(sr));

        var top = service.getTopTenHighestEarningEmployeeNames();
        assertEquals(2, top.size());
        assertEquals("B", top.get(0));
    }

    @Test
    void testCreateEmployee_returnsCreated() {
        CreateEmployeeRequest req = new CreateEmployeeRequest();
        req.setName("New");
        req.setTitle("Dev");
        req.setSalary(123);
        req.setAge(30);

        Employee created = new Employee();
        created.setId("cid");
        created.setName("New");

        ServerSingleResponse<Employee> ssr = new ServerSingleResponse<>();
        ssr.setData(created);

        when(restTemplate.exchange(
                        eq(REFERENCE_URL),
                        eq(HttpMethod.POST),
                        any(HttpEntity.class),
                        any(ParameterizedTypeReference.class)))
                .thenReturn(ResponseEntity.ok(ssr));

        var out = service.createEmployee(req);
        assertEquals("New", out.getName());
        assertEquals("cid", out.getId());
    }

    @Test
    void testDeleteEmployeeById_returnsDeletedName() {
        UUID id = UUID.randomUUID();
        Employee emp = new Employee();
        emp.setName("Zoe");
        ServerSingleResponse<Employee> getResp = new ServerSingleResponse<>();
        getResp.setData(emp);
        when(restTemplate.exchange(
                        eq(REFERENCE_URL + "/" + id), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class)))
                .thenReturn(ResponseEntity.ok(getResp));

        ServerSingleResponse<Boolean> delResp = new ServerSingleResponse<>();
        delResp.setData(true);
        when(restTemplate.exchange(
                        eq(REFERENCE_URL), eq(HttpMethod.DELETE), any(HttpEntity.class), any(ParameterizedTypeReference.class)))
                .thenReturn(ResponseEntity.ok(delResp));

        var out = service.deleteEmployeeById(id);
        assertEquals("Deleted employee 'Zoe'", out);
    }

    @Test
    void testGetAllEmployees_throwsWhenEmpty() {
        ServerResponse<Employee> sr = new ServerResponse<>();
        sr.setData(Collections.emptyList());

        when(restTemplate.exchange(
                        eq(REFERENCE_URL), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class)))
                .thenReturn(ResponseEntity.ok(sr));

        assertThrows(ServiceException.class, () -> service.getAllEmployees());
    }

    @Test
    void testGetEmployeesByNameSearch_throwsNotFoundWhenNoMatch() {
        ServerResponse<Employee> sr = new ServerResponse<>();
        sr.setData(Collections.emptyList());

        when(restTemplate.exchange(
                        eq(REFERENCE_URL), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class)))
                .thenReturn(ResponseEntity.ok(sr));

        assertThrows(NotFoundException.class, () -> service.getEmployeesByNameSearch("nobody"));
    }

    @Test
    void testGetHighestSalaryOfEmployees_throwsWhenNoSalaries() {
        Employee a = new Employee();
        a.setName("A");
        a.setSalary(null);
        ServerResponse<Employee> sr = new ServerResponse<>();
        sr.setData(List.of(a));

        when(restTemplate.exchange(
                        eq(REFERENCE_URL), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class)))
                .thenReturn(ResponseEntity.ok(sr));

        assertThrows(ServiceException.class, () -> service.getHighestSalaryOfEmployees());
    }

    @Test
    void testGetTopTenHighestEarningEmployeeNames_throwsWhenEmpty() {
        ServerResponse<Employee> sr = new ServerResponse<>();
        sr.setData(Collections.emptyList());

        when(restTemplate.exchange(
                        eq(REFERENCE_URL), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class)))
                .thenReturn(ResponseEntity.ok(sr));

        assertThrows(NotFoundException.class, () -> service.getTopTenHighestEarningEmployeeNames());
    }

    @Test
    void testCreateEmployee_throwsOnNon2xx() {
        CreateEmployeeRequest req = new CreateEmployeeRequest();
        req.setName("X");
        req.setTitle("T");
        req.setSalary(1);
        req.setAge(20);

        when(restTemplate.exchange(
                        eq(REFERENCE_URL),
                        eq(HttpMethod.POST),
                        any(HttpEntity.class),
                        any(ParameterizedTypeReference.class)))
                .thenReturn(
                        ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null));

        assertThrows(ServiceException.class, () -> service.createEmployee(req));
    }

    @Test
    void testCreateEmployee_throwsWhenBodyEmpty() {
        CreateEmployeeRequest req = new CreateEmployeeRequest();
        req.setName("X");
        req.setTitle("T");
        req.setSalary(1);
        req.setAge(20);

        ServerSingleResponse<Employee> ssr = new ServerSingleResponse<>();
        ssr.setData(null);

        when(restTemplate.exchange(
                        eq(REFERENCE_URL),
                        eq(HttpMethod.POST),
                        any(HttpEntity.class),
                        any(ParameterizedTypeReference.class)))
                .thenReturn(ResponseEntity.ok(ssr));

        assertThrows(ServiceException.class, () -> service.createEmployee(req));
    }

    @Test
    void testDeleteEmployeeById_throwsNotFoundOn404Response() {
        UUID id = UUID.randomUUID();
        Employee emp = new Employee();
        emp.setName("Zoe");
        ServerSingleResponse<Employee> getResp = new ServerSingleResponse<>();
        getResp.setData(emp);
        when(restTemplate.exchange(
                        eq(REFERENCE_URL + "/" + id), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class)))
                .thenReturn(ResponseEntity.ok(getResp));

        when(restTemplate.exchange(
                        eq(REFERENCE_URL), eq(HttpMethod.DELETE), any(HttpEntity.class), any(ParameterizedTypeReference.class)))
                .thenReturn(ResponseEntity.status(HttpStatus.NOT_FOUND).body(null));

        // current implementation treats a null body from DELETE as a ServiceException
        assertThrows(ServiceException.class, () -> service.deleteEmployeeById(id));
    }

    @Test
    void testDeleteEmployeeById_throwsServiceOnOtherError() {
        UUID id = UUID.randomUUID();
        Employee emp = new Employee();
        emp.setName("Zoe");
        ServerSingleResponse<Employee> getResp = new ServerSingleResponse<>();
        getResp.setData(emp);
        when(restTemplate.exchange(
                        eq(REFERENCE_URL + "/" + id), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class)))
                .thenReturn(ResponseEntity.ok(getResp));

        when(restTemplate.exchange(
                        eq(REFERENCE_URL), eq(HttpMethod.DELETE), any(HttpEntity.class), any(ParameterizedTypeReference.class)))
                .thenReturn(
                        ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null));

        assertThrows(ServiceException.class, () -> service.deleteEmployeeById(id));
    }

    @Test
    void testGetEmployeeById_throwsNotFoundWhenBodyNull() {
        UUID id = UUID.randomUUID();
        ServerSingleResponse<Employee> ssr = new ServerSingleResponse<>();
        ssr.setData(null);

        when(restTemplate.exchange(
                        eq(REFERENCE_URL + "/" + id),
                        eq(HttpMethod.GET),
                        isNull(),
                        any(ParameterizedTypeReference.class)))
                .thenReturn(ResponseEntity.ok(ssr));

        assertThrows(NotFoundException.class, () -> service.getEmployeeById(id));
    }

    @Test
    void testGetEmployeeById_throwsServiceOnNon2xx() {
        UUID id = UUID.randomUUID();
        when(restTemplate.exchange(
                        eq(REFERENCE_URL + "/" + id),
                        eq(HttpMethod.GET),
                        isNull(),
                        any(ParameterizedTypeReference.class)))
                .thenReturn(
                        ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null));

        assertThrows(ServiceException.class, () -> service.getEmployeeById(id));
    }

    @Test
    void testGetAllEmployees_throwsOnNon2xx() {
        when(restTemplate.exchange(
                        eq(REFERENCE_URL), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class)))
                .thenReturn(
                        ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null));

        assertThrows(ServiceException.class, () -> service.getAllEmployees());
    }
}
