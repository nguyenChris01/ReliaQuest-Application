package com.reliaquest.api.controller;

import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.reliaquest.api.controller.advice.ControllerAdvice;
import com.reliaquest.api.exception.NotFoundException;
import com.reliaquest.api.exception.ServiceException;
import com.reliaquest.api.model.CreateEmployeeRequest;
import com.reliaquest.api.model.Employee;
import com.reliaquest.api.service.IEmployeeService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class EmployeeControllerTest {

    private MockMvc mockMvc;
    private IEmployeeService employeeService;
    private ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        employeeService = Mockito.mock(IEmployeeService.class);
        EmployeeController controller = new EmployeeController(employeeService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new ControllerAdvice())
                .build();
    }

    @Test
    void testGetAllEmployees_returnsList() throws Exception {
        Employee e = new Employee();
        e.setId("1");
        e.setName("Alice");

        Mockito.when(employeeService.getAllEmployees()).thenReturn(List.of(e));

        mockMvc.perform(get("/api/v1/employee").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", is(1)))
                .andExpect(jsonPath("$[0].employee_name", is("Alice")));
    }

    @Test
    void testGetEmployeeById_returnsEmployee() throws Exception {
        Employee e = new Employee();
        String id = java.util.UUID.randomUUID().toString();
        e.setId(id);
        e.setName("Bob");

        Mockito.when(employeeService.getEmployeeById(any(UUID.class))).thenReturn(e);

        mockMvc.perform(get("/api/v1/employee/" + id).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employee_name", is("Bob")));
    }

    @Test
    void testSearchEmployees_returnsResults() throws Exception {
        Employee e = new Employee();
        e.setName("Carol");
        Mockito.when(employeeService.getEmployeesByNameSearch(eq("carol"))).thenReturn(List.of(e));

        mockMvc.perform(get("/api/v1/employee/search/carol").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", is(1)))
                .andExpect(jsonPath("$[0].employee_name", is("Carol")));
    }

    @Test
    void testHighestSalary_returnsInteger() throws Exception {
        Mockito.when(employeeService.getHighestSalaryOfEmployees()).thenReturn(12345);

        mockMvc.perform(get("/api/v1/employee/highestSalary").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", is(12345)));
    }

    @Test
    void testTopTenHighestEarningEmployeeNames_returnsList() throws Exception {
        Mockito.when(employeeService.getTopTenHighestEarningEmployeeNames()).thenReturn(List.of("X"));

        mockMvc.perform(get("/api/v1/employee/topTenHighestEarningEmployeeNames")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", is(1)))
                .andExpect(jsonPath("$[0]", is("X")));
    }

    @Test
    void testDeleteEmployee_returnsDeletedWithName() throws Exception {
        UUID id = UUID.randomUUID();
        Mockito.when(employeeService.deleteEmployeeById(eq(id))).thenReturn("Deleted Zoe");

        mockMvc.perform(delete("/api/v1/employee/" + id).accept(MediaType.TEXT_PLAIN))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .string("Deleted Zoe"));
    }

    @Test
    void testCreateEmployee_blankName_returnsBadRequestWithValidationError() throws Exception {
        CreateEmployeeRequest req = new CreateEmployeeRequest();
        req.setName("");
        req.setTitle("Eng");
        req.setSalary(100);
        req.setAge(30);

        mockMvc.perform(post("/api/v1/employee")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Validation failed")))
                .andExpect(jsonPath("$.errors[0].field", is("name")))
                .andExpect(jsonPath("$.errors[0].error", is("Name cannot be blank")));
    }

    @Test
    void testCreateEmployee_ageOutOfRange_returnsBadRequestWithValidationError() throws Exception {
        CreateEmployeeRequest req = new CreateEmployeeRequest();
        req.setName("Eve");
        req.setTitle("Eng");
        req.setSalary(100);
        req.setAge(10);

        mockMvc.perform(post("/api/v1/employee")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Validation failed")))
                .andExpect(jsonPath("$.errors[0].error", is("You must be between ages 16-75")));
    }

    @Test
    void testCreateEmployee_validRequest_returnsCreatedEmployee() throws Exception {
        CreateEmployeeRequest req = new CreateEmployeeRequest();
        req.setName("Frank");
        req.setTitle("Engineer");
        req.setSalary(90000);
        req.setAge(35);

        Employee created = new Employee();
        created.setId("emp-123");
        created.setName("Frank");
        created.setTitle("Engineer");
        created.setSalary(90000);
        created.setAge(35);

        Mockito.when(employeeService.createEmployee(any(CreateEmployeeRequest.class)))
                .thenReturn(created);

        mockMvc.perform(post("/api/v1/employee")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", is("emp-123")))
                .andExpect(jsonPath("$.employee_name", is("Frank")))
                .andExpect(jsonPath("$.employee_title", is("Engineer")))
                .andExpect(jsonPath("$.employee_salary", is(90000)))
                .andExpect(jsonPath("$.employee_age", is(35)));
    }

    @Test
    void testGetAllEmployees_serviceException_mapsTo503() throws Exception {
        Mockito.when(employeeService.getAllEmployees()).thenThrow(new ServiceException("upstream"));

        mockMvc.perform(get("/api/v1/employee").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void getEmployeeById_notFound_mapsTo404() throws Exception {
        UUID id = UUID.randomUUID();
        Mockito.when(employeeService.getEmployeeById(any(UUID.class))).thenThrow(new NotFoundException("missing"));

        mockMvc.perform(get("/api/v1/employee/" + id).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }
}
