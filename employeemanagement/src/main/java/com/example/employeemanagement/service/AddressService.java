package com.example.employeemanagement.service;

import com.example.employeemanagement.dto.address.AddressCreateDto;
import com.example.employeemanagement.dto.address.AddressRequestDto;
import com.example.employeemanagement.dto.address.AddressResponseDto;
import com.example.employeemanagement.entity.Address;
import com.example.employeemanagement.entity.Employee;
import com.example.employeemanagement.exceptions.EntityAlreadyExistsException;
import com.example.employeemanagement.exceptions.EntityNotFoundException;
import com.example.employeemanagement.mapper.AddressMapper;
import com.example.employeemanagement.repository.AddressRepository;
import com.example.employeemanagement.repository.EmployeeRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AddressService {

    private final AddressRepository addressRepository;
    private final AddressMapper addressMapper;
    private final EmployeeRepository employeeRepository;

    @Transactional
    public AddressResponseDto createAddress(AddressRequestDto dto) {
        employeeRepository.findActiveByUserId(dto.getUserId())
                .orElseThrow(() -> new EntityNotFoundException("Employee", "userId", dto.getUserId()));
        if (addressRepository.existsActiveByUserId(dto.getUserId())) {
            throw new EntityAlreadyExistsException("Address", "userId", dto.getUserId());
        }
        Address saved = addressRepository.save(addressMapper.toEntity(dto));
        return addressMapper.toResponseDto(saved);
    }

    @Transactional
    public AddressResponseDto updateAddress(Long userId, AddressCreateDto dto) {
        Address existing = addressRepository.findActiveByUserId(userId)
                .orElseThrow(() -> new EntityNotFoundException("Address", "userId", userId));
        existing.setAddressLine1(dto.getAddressLine1());
        existing.setCity(dto.getCity());
        existing.setState(dto.getState());
        existing.setCountry(dto.getCountry());
        existing.setPostalCode(dto.getPostalCode());
        return addressMapper.toResponseDto(addressRepository.save(existing));
    }

    @Transactional
    public void deleteAddress(Long userId) {
        addressRepository.findActiveByUserId(userId)
                .orElseThrow(() -> new EntityNotFoundException("Address", "userId", userId));
        addressRepository.softDeleteByUserId(userId);
    }

    public AddressResponseDto getAddress(Long userId) {
        Employee existing = employeeRepository.findActiveByUserId(userId)
                .orElseThrow(() -> new EntityNotFoundException("Employee", "userId", userId));
        Address address = addressRepository.findActiveByUserId(userId)
                .orElseThrow(() -> new EntityNotFoundException("Address", "userId", userId));
        return addressMapper.toResponseDto(address);
    }
}
