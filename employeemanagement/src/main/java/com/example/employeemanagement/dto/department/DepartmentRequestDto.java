package com.example.employeemanagement.dto.department;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DepartmentRequestDto {

    @NotBlank(message = "Department code must not be blank")
    @JsonProperty("dept_cd")
    private String deptCode;

    @Size(min = 3, max = 3, message = "Country code must be exactly 3 characters")
    @NotBlank(message = "Country code is required")
    @JsonProperty("cntry_cd")
    private String countryCode;

    @NotBlank(message = "Department name must not be blank")
    @JsonProperty("dept_nm")
    private String departmentName;
}
