package com.example.employeemanagement.dto.address;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AddressRequestDto {

    @NotNull(message = "User identifier is required")
    private Long userId;

    @NotBlank(message = "Address line 1 must not be blank")
    private String addressLine1;

    @NotBlank(message = "City name must not be blank")
    private String city;

    private String state;

    @NotBlank(message = "Country name must not be blank")
    private String country;

    @NotBlank(message = "Postal code must not be blank")
    private String postalCode;
}
