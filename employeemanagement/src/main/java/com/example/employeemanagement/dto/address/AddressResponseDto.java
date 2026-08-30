package com.example.employeemanagement.dto.address;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AddressResponseDto {

    private Long userAddressId;
    private Long userId;
    private String addressLine1;
    private String city;
    private String state;
    private String country;
    private String postalCode;

    private Character status;
    private LocalDateTime createdDate;
    private LocalDateTime lastUpdatedDate;
}
