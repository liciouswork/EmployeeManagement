package com.example.employeemanagement.dto.employee;

import com.example.employeemanagement.dto.address.AddressResponseDto;
import com.example.employeemanagement.enums.EmpStatus;
import com.example.employeemanagement.enums.UserType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmployeeResponseDto {

    private Long userId;
    private String userEmail;
    private UserType userType;
    private String userTitle;
    private String firstName;
    private String middleName;
    private String lastName;
    private String preferredName;
    private AddressResponseDto address;

    private String deptCode;
    private String departmentName;

    private String phoneNumber;

    private Long managerUserId;
    private String managerName;
    private String managerEmail;

    private Long relationshipManagerUserId;
    private String relationshipManagerName;

    private String userCountry;
    private LocalDate hireDate;
    private EmpStatus userStatus;

    private Character status;
    private LocalDateTime createdDate;
    private LocalDateTime lastUpdatedDate;
}
