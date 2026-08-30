package com.example.employeemanagement.dto.title;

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
public class TitleRequestDto {

    @Size(max = 3, message = "Country code cannot exceed 3 characters")
    @JsonProperty("cntry_cd")
    private String countryCode;

    @NotBlank(message = "Job title must not be blank")
    @JsonProperty("cprt_user_ttl")
    private String userTitle;

    @NotBlank(message = "Department code must not be blank")
    @JsonProperty("dept_cd")
    private String deptCode;
}
