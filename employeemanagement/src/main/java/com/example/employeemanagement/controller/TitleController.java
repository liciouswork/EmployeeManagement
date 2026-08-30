package com.example.employeemanagement.controller;

import com.example.employeemanagement.dto.ApiResponse;
import com.example.employeemanagement.dto.title.TitleRequestDto;
import com.example.employeemanagement.dto.title.TitleResponseDto;
import com.example.employeemanagement.service.TitleService;
import com.example.employeemanagement.specification.TitleSearchCriteria;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/titles")
@RequiredArgsConstructor
public class TitleController {

    private final TitleService titleService;

    @PostMapping
    public ResponseEntity<ApiResponse<TitleResponseDto>> createTitle(
            @Valid @RequestBody TitleRequestDto dto) {
        TitleResponseDto created = titleService.createTitle(dto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(created, "title created successfully"));
    }
    @PutMapping
    public ResponseEntity<ApiResponse<TitleResponseDto>> updateTitle(
            @RequestParam String deptCode,
            @RequestParam String countryCode,
            @RequestParam String userTitle,
            @Valid @RequestBody TitleRequestDto dto) {
        TitleResponseDto updated = titleService.updateTitle(deptCode, countryCode, userTitle, dto);
        return ResponseEntity.ok(ApiResponse.success(updated, "title updated successfully"));
    }

    @DeleteMapping
    public ResponseEntity<ApiResponse<Void>> deleteTitle(
            @RequestParam String deptCode,
            @RequestParam String countryCode,
            @RequestParam String userTitle) {
        titleService.deleteTitle(deptCode, countryCode, userTitle);
        return ResponseEntity.ok(ApiResponse.success(null, "title deleted successfully"));
    }

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<List<TitleResponseDto>>> searchTitles(TitleSearchCriteria criteria) {
        List<TitleResponseDto> results = titleService.searchTitles(criteria);
        return ResponseEntity.ok(ApiResponse.success(results, "titles fetched successfully"));
    }
}
