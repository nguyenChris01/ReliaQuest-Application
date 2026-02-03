package com.reliaquest.api.controller.advice;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.reliaquest.api.exception.NotFoundException;
import com.reliaquest.api.exception.ServiceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

public class ControllerAdviceTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        TestController controller = new TestController();
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new ControllerAdvice())
                .build();
    }

    @Test
    void testServiceException_mapsTo503() throws Exception {
        mockMvc.perform(get("/test/service").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void testNotFoundException_mapsTo404() throws Exception {
        mockMvc.perform(get("/test/notfound").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    void testGenericException_mapsTo500() throws Exception {
        mockMvc.perform(get("/test/generic").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isInternalServerError());
    }

    @RestController
    @RequestMapping("/test")
    static class TestController {
        @GetMapping("/service")
        public void mockService() {
            throw new ServiceException("upstream error");
        }

        @GetMapping("/notfound")
        public void mockNotFound() {
            throw new NotFoundException("missing");
        }

        @GetMapping("/generic")
        public void mockGeneric() {
            throw new RuntimeException("boom");
        }
    }
}
