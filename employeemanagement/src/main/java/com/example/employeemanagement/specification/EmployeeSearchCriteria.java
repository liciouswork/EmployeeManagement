package com.example.employeemanagement.specification;

import com.example.employeemanagement.enums.EmpStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;

@Data
@Builder
public class EmployeeSearchCriteria {
    private String deptCode;
    private EmpStatus userStatus;
    private Long managerUserId;
    private String userCountry;
    private String name;
    private LocalDate hiredFrom;
    private LocalDate hiredTo;
}
