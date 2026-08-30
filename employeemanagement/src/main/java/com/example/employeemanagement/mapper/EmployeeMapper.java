package com.example.employeemanagement.mapper;

import com.example.employeemanagement.dto.address.AddressResponseDto;
import com.example.employeemanagement.dto.employee.EmployeeResponseDto;
import com.example.employeemanagement.dto.employee.EmployeeCreateRequestDto;
import com.example.employeemanagement.dto.employee.EmployeeUpdateRequestDto;
import com.example.employeemanagement.entity.Employee;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;

@Component
public class EmployeeMapper {

    public Employee toEntity(EmployeeCreateRequestDto dto) {
        Employee employee = new Employee();
        BeanUtils.copyProperties(dto, employee);
        return employee;
    }

    public void updateEntityFromDto(EmployeeUpdateRequestDto dto, Employee existing) {
        BeanUtils.copyProperties(dto, existing);
    }

    public EmployeeResponseDto toResponseDto(Employee entity, String departmentName,
                                             String managerName, String managerEmail,
                                             String relationshipManagerName,
                                             AddressResponseDto address) {
        EmployeeResponseDto dto = new EmployeeResponseDto();
        BeanUtils.copyProperties(entity, dto);
        dto.setDepartmentName(departmentName);
        dto.setManagerName(managerName);
        dto.setManagerEmail(managerEmail);
        dto.setRelationshipManagerName(relationshipManagerName);
        dto.setAddress(address);
        return dto;
    }
}
