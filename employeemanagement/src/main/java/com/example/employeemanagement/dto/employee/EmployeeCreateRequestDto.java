package com.example.employeemanagement.dto.employee;

import com.example.employeemanagement.dto.address.AddressCreateDto;
import com.example.employeemanagement.dto.credential.CredentialCreateDto;
import com.example.employeemanagement.enums.EmpStatus;
import com.example.employeemanagement.enums.UserType;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmployeeCreateRequestDto {

    @NotBlank(message = "Email address must not be blank")
    @Email(message = "Please provide a valid email format")
    @Size(max = 255, message = "Email address cannot exceed 255 characters")
    @Pattern(
            regexp = "^[A-Za-z0-9._%+-]+@(copart\\.com|gmail\\.com)$",
            message = "Email domain must be either @copart.com or @gmail.com"
    )
    private String userEmail;

    @NotNull(message = "Employee user type must be specified")
    @Valid
    private UserType userType;

    @Size(max = 150, message = "Job title cannot exceed 150 characters")
    private String userTitle;

    @NotBlank(message = "First name must not be blank")
    @Size(max = 100, message = "First name cannot exceed 100 characters")
    private String firstName;

    @Size(max = 100, message = "Middle name cannot exceed 100 characters")
    private String middleName;

    @NotBlank(message = "Last name must not be blank")
    @Size(max = 100, message = "Last name cannot exceed 100 characters")
    private String lastName;

    @Size(max = 200, message = "Preferred name cannot exceed 200 characters")
    private String preferredName;

    @NotBlank(message = "Department code must not be blank")
    @Size(max = 15, message = "Department code cannot exceed 15 characters")
    private String deptCode;

    @Size(max = 15, message = "Department category code cannot exceed 15 characters")
    private String departmentCategoryCode;

    @Pattern(regexp = "^\\+?[0-9()\\-\\s]{7,20}$", message = "Please provide a valid phone number format")
    private String phoneNumber;

    private Long managerUserId;

    private Long relationshipManagerUserId;

    @Size(min = 3, max = 3, message = "Country code must be exactly 3 characters")
    private String userCountry;

    @Valid
    private AddressCreateDto address;

    @NotNull(message = "User credentials must be provided")
    @Valid
    private CredentialCreateDto credential;

    @NotNull(message = "Hire date must be specified")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate hireDate;

    @NotNull(message = "Employee status must be specified")
    private EmpStatus userStatus;
}
