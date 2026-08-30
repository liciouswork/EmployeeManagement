package com.example.employeemanagement.controller;

import com.example.employeemanagement.dto.ApiResponse;
import com.example.employeemanagement.dto.employee.EmployeeResponseDto;
import com.example.employeemanagement.dto.title.TitleResponseDto;
import com.example.employeemanagement.dto.employee.EmployeeCreateRequestDto;
import com.example.employeemanagement.dto.employee.EmployeeUpdateRequestDto;
import com.example.employeemanagement.service.EmployeeService;
import com.example.employeemanagement.service.UserCredentialService;
import com.example.employeemanagement.specification.EmployeeSearchCriteria;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@RestController
@RequestMapping("/employees")
@RequiredArgsConstructor
public class EmployeeController {

    private final EmployeeService employeeService;
    private final UserCredentialService userCredentialService;

    @PostMapping
    public ResponseEntity<ApiResponse<EmployeeResponseDto>> createEmployee(
            @Valid @RequestBody EmployeeCreateRequestDto dto) {
        EmployeeResponseDto created = employeeService.createEmployee(dto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(created, "employee created successfully"));
    }

    @PutMapping("/{userId}")
    public ResponseEntity<ApiResponse<EmployeeResponseDto>> updateEmployee(
            @PathVariable Long userId, @Valid @RequestBody EmployeeUpdateRequestDto dto) {
        EmployeeResponseDto updated = employeeService.updateEmployee(userId, dto);
        return ResponseEntity.ok(ApiResponse.success(updated, "employee updated successfully"));
    }

    @DeleteMapping("/{userId}")
    public ResponseEntity<ApiResponse<Void>> deleteEmployee(@PathVariable Long userId) {
        employeeService.deleteEmployee(userId);
        return ResponseEntity.ok(ApiResponse.success(null, "employee deleted successfully"));
    }

    @GetMapping("/{userId}")
    public ResponseEntity<ApiResponse<EmployeeResponseDto>> getEmployee(@PathVariable Long userId) {
        EmployeeResponseDto dto = employeeService.getEmployee(userId);
        return ResponseEntity.ok(ApiResponse.success(dto, "employee fetched successfully"));
    }

    @GetMapping("/{userId}/title")
    public ResponseEntity<ApiResponse<TitleResponseDto>> getEmployeeTitle(@PathVariable Long userId) {
        TitleResponseDto dto = employeeService.getEmployeeTitleDetails(userId);
        return ResponseEntity.ok(ApiResponse.success(dto, "employee title fetched successfully"));
    }

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<Page<EmployeeResponseDto>>> searchEmployees(
            EmployeeSearchCriteria criteria,
            @PageableDefault(size = 20, sort = "userId") Pageable pageable) {
        Page<EmployeeResponseDto> results = employeeService.searchEmployees(criteria, pageable);
        return ResponseEntity.ok(ApiResponse.success(results, "employees fetched successfully"));
    }

    @GetMapping("/export")
    public void exportEmployees(
            EmployeeSearchCriteria criteria,
            @RequestParam(name = "format", defaultValue = "csv") String format,
            HttpServletResponse response) throws IOException {

        String normalized = format.trim().toLowerCase();
        String today = java.time.LocalDate.now().toString();

        switch (normalized) {
            case "xlsx" -> {
                response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
                response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"employees_" + today + ".xlsx\"");
                employeeService.writeEmployeesExcel(criteria, response.getOutputStream());
            }
            case "csv" -> {
                response.setContentType("text/csv");
                response.setCharacterEncoding("UTF-8");
                response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"employees_" + today + ".csv\"");
                employeeService.writeEmployeesCsv(criteria, response.getWriter());
            }
            default -> throw new IllegalArgumentException("Unsupported export format: '" + format + "'. Allowed formats are 'csv' or 'xlsx'.");
        }
    }


}
