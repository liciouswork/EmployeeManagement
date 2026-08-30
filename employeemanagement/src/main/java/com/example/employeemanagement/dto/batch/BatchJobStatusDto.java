package com.example.employeemanagement.dto.batch;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BatchJobStatusDto {
    private String jobId;
    private String fileName;
    private String status;
    private Integer totalRecords;
    private Integer successCount;
    private Integer failureCount;
    private List<RowError> errors;
    private LocalDateTime submittedAt;
    private LocalDateTime completedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RowError {
        private int row;
        private String message;
    }
}
