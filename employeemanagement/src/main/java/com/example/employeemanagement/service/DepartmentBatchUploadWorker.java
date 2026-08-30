package com.example.employeemanagement.service;

import com.example.employeemanagement.dto.batch.BatchJobStatusDto;
import com.example.employeemanagement.dto.department.DepartmentRequestDto;
import com.example.employeemanagement.entity.BatchUploadJob;
import com.example.employeemanagement.enums.BatchJobStatus;
import com.example.employeemanagement.repository.BatchUploadJobRepository;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

@Component
@RequiredArgsConstructor
@Slf4j
public class DepartmentBatchUploadWorker {

    private final BatchUploadJobRepository jobRepository;
    private final DepartmentService departmentService;
    private final ObjectMapper objectMapper;
    private final Validator validator;

    @com.example.employeemanagement.aspect.TrackExecutionTime(value = "Async Department Batch Processing", slowThresholdMs = 1000)
    @Async("batchUploadExecutor")
    public void processAsync(String jobId, byte[] content, String extension, Authentication callerAuth) {
        SecurityContextHolder.getContext().setAuthentication(callerAuth);
        try {
            List<DepartmentRequestDto> rows;
            try {
                rows = switch (extension) {
                    case "json" -> parseJson(content);
                    case "xlsx" -> parseExcel(content);
                    default -> parseCsv(content);
                };
            } catch (Exception e) {
                log.warn("batch upload job {} failed to parse", jobId, e);
                failJob(jobId, "could not parse file: " + e.getMessage());
                return;
            }

            BatchUploadJob job = jobRepository.findById(jobId).orElseThrow();
            job.setStatus(BatchJobStatus.IN_PROGRESS);
            job.setTotalRecords(rows.size());
            jobRepository.save(job);

            List<BatchJobStatusDto.RowError> errors = new ArrayList<>();
            int successCount = 0;

            for (int i = 0; i < rows.size(); i++) {
                int rowNum = i + 1;
                DepartmentRequestDto dto = rows.get(i);

                Set<ConstraintViolation<DepartmentRequestDto>> violations = validator.validate(dto);
                if (!violations.isEmpty()) {
                    String msg = violations.stream()
                            .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                            .collect(Collectors.joining("; "));
                    errors.add(BatchJobStatusDto.RowError.builder().row(rowNum).message(msg).build());
                    continue;
                }

                try {
                    departmentService.createDepartment(dto);
                    successCount++;
                } catch (Exception e) {
                    errors.add(BatchJobStatusDto.RowError.builder().row(rowNum).message(e.getMessage()).build());
                }
            }

            job.setSuccessCount(successCount);
            job.setFailureCount(errors.size());
            job.setStatus(errors.isEmpty() ? BatchJobStatus.COMPLETED : BatchJobStatus.COMPLETED_WITH_ERRORS);
            job.setErrorDetails(errors.isEmpty() ? null : toJson(errors));
            job.setCompletedAt(LocalDateTime.now());
            jobRepository.save(job);

        } catch (Exception e) {
            log.error("batch upload job {} failed unexpectedly", jobId, e);
            failJob(jobId, e.getMessage());
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private List<DepartmentRequestDto> parseJson(byte[] content) throws IOException {
        return objectMapper.readValue(content, new TypeReference<List<DepartmentRequestDto>>() {});
    }

    private List<DepartmentRequestDto> parseCsv(byte[] content) throws IOException {
        List<DepartmentRequestDto> result = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new ByteArrayInputStream(content), StandardCharsets.UTF_8))) {
            String headerLine = reader.readLine();
            if (headerLine == null) return result;
            String[] headers = splitCsvLine(headerLine);

            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;
                String[] values = splitCsvLine(line);
                Map<String, String> row = new HashMap<>();
                for (int i = 0; i < headers.length && i < values.length; i++) {
                    String v = values[i].trim();
                    row.put(headers[i].trim(), v.isEmpty() ? null : v);
                }
                result.add(mapRowToDto(row));
            }
        }
        return result;
    }
    private List<DepartmentRequestDto> parseExcel(byte[] content) throws IOException {
        List<DepartmentRequestDto> result = new ArrayList<>();
        try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(content))) {
            Sheet sheet = workbook.getSheetAt(0);
            Iterator<Row> rowIterator = sheet.iterator();
            if (!rowIterator.hasNext()) return result;

            Row headerRow = rowIterator.next();
            List<String> headers = new ArrayList<>();
            for (Cell cell : headerRow) headers.add(cell.getStringCellValue().trim());

            DataFormatter formatter = new DataFormatter();
            while (rowIterator.hasNext()) {
                Row excelRow = rowIterator.next();
                if (isRowEmpty(excelRow)) continue;

                Map<String, String> row = new HashMap<>();
                for (int i = 0; i < headers.size(); i++) {
                    Cell cell = excelRow.getCell(i, Row.MissingCellPolicy.CREATE_NULL_AS_BLANK);
                    String v = formatter.formatCellValue(cell).trim();
                    row.put(headers.get(i), v.isEmpty() ? null : v);
                }
                result.add(mapRowToDto(row));
            }
        }
        return result;
    }

    private boolean isRowEmpty(Row row) {
        if (row == null) return true;
        for (Cell cell : row) {
            if (cell != null && cell.getCellType() != CellType.BLANK) return false;
        }
        return true;
    }

    private String[] splitCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (char c : line.toCharArray()) {
            if (c == '"') {
                inQuotes = !inQuotes;
            } else if (c == ',' && !inQuotes) {
                fields.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        fields.add(current.toString());
        return fields.toArray(new String[0]);
    }

    private DepartmentRequestDto mapRowToDto(Map<String, String> row) {
        return DepartmentRequestDto.builder()
                .deptCode(row.get("dept_cd"))
                .countryCode(row.get("cntry_cd"))
                .departmentName(row.get("dept_nm"))
                .build();
    }

    private void failJob(String jobId, String message) {
        jobRepository.findById(jobId).ifPresent(job -> {
            job.setStatus(BatchJobStatus.FAILED);
            job.setErrorDetails(toJson(List.of(
                    BatchJobStatusDto.RowError.builder().row(0).message(message).build())));
            job.setCompletedAt(LocalDateTime.now());
            jobRepository.save(job);
        });
    }

    private String toJson(List<BatchJobStatusDto.RowError> errors) {
        try {
            return objectMapper.writeValueAsString(errors);
        } catch (Exception e) {
            log.error("failed to serialize batch job errors", e);
            return null;
        }
    }
}
