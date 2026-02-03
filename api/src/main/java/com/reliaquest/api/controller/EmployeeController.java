package com.reliaquest.api.controller;

import com.reliaquest.api.model.CreateEmployeeRequest;
import com.reliaquest.api.model.Employee;
import com.reliaquest.api.service.IEmployeeService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Thin controller that delegates to the service and lets exceptions bubble to ControllerAdvice.
 */
@RestController
@RequestMapping("/api/v1/employee")
@Slf4j
@RequiredArgsConstructor
public class EmployeeController {

    private final IEmployeeService employeeService;

    /**
     * Retrieve all employees from the upstream mock server.
     * <p>
     * This method delegates to {@link IEmployeeService#getAllEmployees()} and returns a 200 OK
     * with the full list of employees. Any upstream failures or missing-data conditions are
     * surfaced as exceptions and handled centrally by the application's {@code @ControllerAdvice}.
     *
     * @return ResponseEntity containing a list of all employees (200 OK)
     */
    @GetMapping()
    public ResponseEntity<List<Employee>> getAllEmployees() {
        List<Employee> employees = employeeService.getAllEmployees();
        return ResponseEntity.status(HttpStatus.OK).body(employees);
    }

    /**
     * Search employees by a name fragment (case-insensitive).
     * <p>
     * Example: GET /api/v1/employee/search/joe will return employees whose name contains "joe" (case-insensitive).
     * The controller delegates to {@link IEmployeeService#getEmployeesByNameSearch(String)} which performs the
     * upstream request and filtering. If the provided fragment is empty or blank, the service will return all employees.
     * Errors from the upstream service are propagated and handled by {@code @ControllerAdvice}.
     *
     * @param employeeName the name fragment to search for (case-insensitive)
     * @return ResponseEntity containing a list of matching employees (200 OK)
     */
    @GetMapping("/search/{employeeName}")
    public ResponseEntity<List<Employee>> getEmployeesByNameSearch(@PathVariable String employeeName) {
        List<Employee> results = employeeService.getEmployeesByNameSearch(employeeName);
        return ResponseEntity.status(HttpStatus.OK).body(results);
    }

    /**
     * Retrieve a single employee by id.
     * <p>
     * GET /api/v1/employee/{id} delegates to {@link IEmployeeService#getEmployeeById(UUID)}.
     * If the employee cannot be found the service throws {@code NotFoundException} and the
     * global exception handler maps it to HTTP 404.
     *
     * @param id employee id
     * @return single Employee (200 OK)
     */
    @GetMapping("/{id}")
    public ResponseEntity<Employee> getEmployeeById(@PathVariable UUID id) {
        Employee employee = employeeService.getEmployeeById(id);
        return ResponseEntity.status(HttpStatus.OK).body(employee);
    }

    /**
     * Return the highest salary among employees.
     * <p>
     * Delegates to {@link IEmployeeService#getHighestSalaryOfEmployees()} and returns the integer salary.
     * If upstream data is unavailable or if salaries are missing, a ServiceException will be thrown and
     * mapped by the global exception handler.
     *
     * @return ResponseEntity containing the highest salary (200 OK)
     */
    @GetMapping("/highestSalary")
    public ResponseEntity<Integer> getHighestSalaryOfEmployees() {
        Integer highestSalary = employeeService.getHighestSalaryOfEmployees();
        return ResponseEntity.status(HttpStatus.OK).body(highestSalary);
    }

    /**
     * Return the names of the top 10 highest earning employees, ordered by salary descending.
     * <p>
     * Behavior details:
     * - Fetches all employees from the upstream mock server and sorts them by salary (highest first).
     * - Employees with null salaries or null names are ignored.
     * - Returns at most 10 names; if fewer than 10 employees exist, returns as many as available.
     * - Upstream/service errors are propagated and handled by the global {@code @ControllerAdvice}.
     *
     * @return ResponseEntity containing a list of up to 10 employee names (200 OK)
     */
    @GetMapping("/topTenHighestEarningEmployeeNames")
    public ResponseEntity<List<String>> getTopTenHighestEarningEmployeeNames() {
        List<String> names = employeeService.getTopTenHighestEarningEmployeeNames();
        return ResponseEntity.status(HttpStatus.OK).body(names);
    }

    /**
     * Create a new employee.
     * <p>
     * Accepts a {@link CreateEmployeeRequest} in the request body, delegates to the service's
     * {@link IEmployeeService#createEmployee(CreateEmployeeRequest)} method, and returns a 201 Created
     * response with the location of the new employee resource if possible.
     *
     * @param employeeInput the employee data to create
     * @return ResponseEntity containing the created employee (201 Created)
     */
    @PostMapping()
    public ResponseEntity<Employee> createEmployee(@Valid @RequestBody CreateEmployeeRequest employeeInput) {
        Employee created = employeeService.createEmployee(employeeInput);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    /**
     * Delete an employee by id.
     * <p>
     * DELETE /api/v1/employee/{id} delegates to {@link IEmployeeService#deleteEmployeeById(UUID)}.
     * If the employee does not exist the service will throw {@code NotFoundException} which the global
     * exception handler will map to HTTP 404. On success this returns a 200 OK with a short message.
     *
     * @param id the id of the employee to delete (string form)
     * @return ResponseEntity containing a short status message (200 OK)
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteEmployeeById(@PathVariable UUID id) {
        String result = employeeService.deleteEmployeeById(id);
        return ResponseEntity.status(HttpStatus.OK).body(result);
    }
}
