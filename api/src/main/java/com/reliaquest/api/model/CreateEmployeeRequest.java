package com.reliaquest.api.model;

import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class CreateEmployeeRequest {
    @NotBlank(message = "Name cannot be blank")
    private String name;

    @NotNull(message = "Salary is required") @Positive(message = "Salary must be a positive integer") private Integer salary;

    @NotNull(message = "Age is required") @Min(value = 16, message = "You must be between ages 16-75")
    @Max(value = 75, message = "You must be between ages 16-75")
    private Integer age;

    @NotBlank(message = "Title cannot be blank")
    private String title;
}
