package com.example.employeemanagement.controller;

import com.example.employeemanagement.dto.address.AddressCreateDto;
import com.example.employeemanagement.dto.address.AddressRequestDto;
import com.example.employeemanagement.dto.address.AddressResponseDto;
import com.example.employeemanagement.dto.ApiResponse;
import com.example.employeemanagement.service.AddressService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/addresses")
@RequiredArgsConstructor
public class AddressController {

    private final AddressService addressService;

    @PostMapping
    public ResponseEntity<ApiResponse<AddressResponseDto>> createAddress(
            @Valid @RequestBody AddressRequestDto dto) {
        AddressResponseDto created = addressService.createAddress(dto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(created, "address created successfully"));
    }

    @PutMapping("/{userId}")
    public ResponseEntity<ApiResponse<AddressResponseDto>> updateAddress(
            @PathVariable Long userId, @Valid @RequestBody AddressCreateDto dto) {
        AddressResponseDto updated = addressService.updateAddress(userId, dto);
        return ResponseEntity.ok(ApiResponse.success(updated, "address updated successfully"));
    }

    @DeleteMapping("/{userId}")
    public ResponseEntity<ApiResponse<Void>> deleteAddress(@PathVariable Long userId) {
        addressService.deleteAddress(userId);
        return ResponseEntity.ok(ApiResponse.success(null, "address deleted successfully"));
    }

    @GetMapping("/{userId}")
    public ResponseEntity<ApiResponse<AddressResponseDto>> getAddress(@PathVariable Long userId) {
        AddressResponseDto dto = addressService.getAddress(userId);
        return ResponseEntity.ok(ApiResponse.success(dto, "address fetched successfully"));
    }
}
