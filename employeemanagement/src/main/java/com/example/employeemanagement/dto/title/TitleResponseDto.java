package com.example.employeemanagement.dto.title;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TitleResponseDto {

    private Long id;
    private String countryCode;
    private String userTitle;
    private String deptCode;
    private String departmentName;

    private Character status;
    private LocalDateTime createdDate;
    private LocalDateTime lastUpdatedDate;
}
