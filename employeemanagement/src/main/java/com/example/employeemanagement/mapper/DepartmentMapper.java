package com.example.employeemanagement.mapper;

import com.example.employeemanagement.dto.department.DepartmentRequestDto;
import com.example.employeemanagement.dto.department.DepartmentResponseDto;
import com.example.employeemanagement.entity.Department;
import org.springframework.stereotype.Component;

@Component
public class DepartmentMapper {

    public Department toEntity(DepartmentRequestDto dto) {
        return Department.builder()
                .deptCode(dto.getDeptCode())
                .countryCode(dto.getCountryCode())
                .departmentName(dto.getDepartmentName())
                .build();
    }

    public DepartmentResponseDto toResponseDto(Department entity, long activeEmployeeCount) {
        return DepartmentResponseDto.builder()
                .deptId(entity.getDeptId())
                .deptCode(entity.getDeptCode())
                .countryCode(entity.getCountryCode())
                .departmentName(entity.getDepartmentName())
                .activeEmployeeCount(activeEmployeeCount)
                .status(entity.getStatus())
                .createdDate(entity.getCreatedDate())
                .lastUpdatedDate(entity.getLastUpdatedDate())
                .build();
    }
}
