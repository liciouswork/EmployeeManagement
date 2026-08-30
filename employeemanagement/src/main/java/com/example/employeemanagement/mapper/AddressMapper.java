package com.example.employeemanagement.mapper;

import com.example.employeemanagement.dto.address.AddressRequestDto;
import com.example.employeemanagement.dto.address.AddressResponseDto;
import com.example.employeemanagement.dto.address.AddressCreateDto;
import com.example.employeemanagement.entity.Address;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;

@Component
public class AddressMapper {

    public Address toEntity(AddressRequestDto dto) {
        return Address.builder()
                .userId(dto.getUserId())
                .addressLine1(dto.getAddressLine1())
                .city(dto.getCity())
                .state(dto.getState())
                .country(dto.getCountry())
                .postalCode(dto.getPostalCode())
                .build();
    }

    public Address toEntity(AddressCreateDto dto, Long userId) {
        Address address = new Address();
        BeanUtils.copyProperties(dto, address);
        address.setUserId(userId);
        return address;
    }

    public AddressResponseDto toResponseDto(Address entity) {
        return AddressResponseDto.builder()
                .userAddressId(entity.getUserAddressId())
                .userId(entity.getUserId())
                .addressLine1(entity.getAddressLine1())
                .city(entity.getCity())
                .state(entity.getState())
                .country(entity.getCountry())
                .postalCode(entity.getPostalCode())
                .status(entity.getStatus())
                .createdDate(entity.getCreatedDate())
                .lastUpdatedDate(entity.getLastUpdatedDate())
                .build();
    }
}
