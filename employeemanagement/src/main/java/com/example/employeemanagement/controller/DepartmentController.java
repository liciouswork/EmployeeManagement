package com.example.employeemanagement.controller;

import com.example.employeemanagement.dto.ApiResponse;
import com.example.employeemanagement.dto.department.DepartmentRequestDto;
import com.example.employeemanagement.dto.department.DepartmentResponseDto;
import com.example.employeemanagement.service.DepartmentService;
import com.example.employeemanagement.specification.DepartmentSearchCriteria;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/departments")
@RequiredArgsConstructor
public class DepartmentController {

    private final DepartmentService departmentService;

    @PostMapping
    public ResponseEntity<ApiResponse<DepartmentResponseDto>> createDepartment(
            @Valid @RequestBody DepartmentRequestDto dto) {
        DepartmentResponseDto created = departmentService.createDepartment(dto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(created, "department created successfully"));
    }


    @PutMapping("/{deptCode}/{countryCode}")
    public ResponseEntity<ApiResponse<DepartmentResponseDto>> updateDepartment(
            @PathVariable String deptCode, @PathVariable String countryCode, @Valid @RequestBody DepartmentRequestDto dto) {
        DepartmentResponseDto updated = departmentService.updateDepartment(deptCode, countryCode, dto);
        return ResponseEntity.ok(ApiResponse.success(updated, "department updated successfully"));
    }

    @DeleteMapping("/{deptCode}/{countryCode}")
    public ResponseEntity<ApiResponse<Void>> deleteDepartment(
            @PathVariable String deptCode, @PathVariable String countryCode) {
        departmentService.deleteDepartment(deptCode, countryCode);
        return ResponseEntity.ok(ApiResponse.success(null, "department deleted successfully"));
    }

    @GetMapping("/{deptCode}/{countryCode}")
    public ResponseEntity<ApiResponse<DepartmentResponseDto>> getDepartment(
            @PathVariable String deptCode, @PathVariable String countryCode) {
        DepartmentResponseDto dto = departmentService.getDepartment(deptCode, countryCode);
        return ResponseEntity.ok(ApiResponse.success(dto, "department fetched successfully"));
    }

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<List<DepartmentResponseDto>>> searchDepartments(
            DepartmentSearchCriteria criteria) {
        List<DepartmentResponseDto> results = departmentService.searchDepartments(criteria);
        return ResponseEntity.ok(ApiResponse.success(results, "departments fetched successfully"));
    }
}
