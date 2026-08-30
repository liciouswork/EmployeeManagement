package com.example.employeemanagement.specification;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class TitleSearchCriteria {
    private String deptCode;
    private String countryCode;
    private String titleContains;
}
