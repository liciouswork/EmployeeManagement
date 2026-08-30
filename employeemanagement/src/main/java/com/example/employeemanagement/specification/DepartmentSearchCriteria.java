package com.example.employeemanagement.specification;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class DepartmentSearchCriteria {
    private String deptCode;
    private String countryCode;
    private String name;
}
