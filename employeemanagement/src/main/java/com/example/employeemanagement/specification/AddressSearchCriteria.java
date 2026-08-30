package com.example.employeemanagement.specification;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AddressSearchCriteria {
    private Long userId;
    private String city;
    private String state;
    private String country;
    private String postalCode;
    private String addressLineContains;
}
