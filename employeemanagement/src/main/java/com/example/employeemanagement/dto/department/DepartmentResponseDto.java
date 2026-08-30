package com.example.employeemanagement.dto.department;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DepartmentResponseDto {
    private Long deptId;
    private String deptCode;
    private String countryCode;
    private String departmentName;
    private long activeEmployeeCount;
    private Character status;
    private LocalDateTime createdDate;
    private LocalDateTime lastUpdatedDate;
}
