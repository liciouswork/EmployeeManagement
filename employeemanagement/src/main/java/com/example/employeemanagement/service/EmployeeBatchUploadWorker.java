package com.example.employeemanagement.service;

import com.example.employeemanagement.dto.address.AddressCreateDto;
import com.example.employeemanagement.dto.batch.BatchJobStatusDto;
import com.example.employeemanagement.dto.credential.CredentialCreateDto;
import com.example.employeemanagement.dto.employee.EmployeeCreateRequestDto;
import com.example.employeemanagement.entity.BatchUploadJob;
import com.example.employeemanagement.enums.BatchJobStatus;
import com.example.employeemanagement.enums.EmpStatus;
import com.example.employeemanagement.enums.Role;
import com.example.employeemanagement.enums.UserType;
import com.example.employeemanagement.repository.BatchUploadJobRepository;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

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
public class EmployeeBatchUploadWorker {

    private final BatchUploadJobRepository jobRepository;
    private final EmployeeService employeeService;
    private final ObjectMapper objectMapper;
    private final Validator validator;

    @com.example.employeemanagement.aspect.TrackExecutionTime(value = "Async Employee Batch Processing", slowThresholdMs = 1000)
    @Async("batchUploadExecutor")
    public void processAsync(String jobId, byte[] content, String extension, Authentication callerAuth) {
        SecurityContextHolder.getContext().setAuthentication(callerAuth);
        try {
            List<EmployeeCreateRequestDto> rows;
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
                EmployeeCreateRequestDto dto = rows.get(i);

                Set<ConstraintViolation<EmployeeCreateRequestDto>> violations = validator.validate(dto);
                if (!violations.isEmpty()) {
                    String msg = violations.stream()
                            .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                            .collect(Collectors.joining("; "));
                    errors.add(BatchJobStatusDto.RowError.builder().row(rowNum).message(msg).build());
                    continue;
                }

                try {
                    employeeService.createEmployee(dto);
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

    private List<EmployeeCreateRequestDto> parseJson(byte[] content) throws IOException {
        return objectMapper.readValue(content, new TypeReference<List<EmployeeCreateRequestDto>>() {});
    }

    private List<EmployeeCreateRequestDto> parseCsv(byte[] content) throws IOException {
        List<EmployeeCreateRequestDto> result = new ArrayList<>();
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
    private List<EmployeeCreateRequestDto> parseExcel(byte[] content) throws IOException {
        List<EmployeeCreateRequestDto> result = new ArrayList<>();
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

    private EmployeeCreateRequestDto mapRowToDto(Map<String, String> row) {
        EmployeeCreateRequestDto dto = new EmployeeCreateRequestDto();
        dto.setUserEmail(row.get("userEmail"));
        dto.setUserType(parseEnum(UserType.class, row.get("userType")));
        dto.setUserTitle(row.get("userTitle"));
        dto.setFirstName(row.get("firstName"));
        dto.setMiddleName(row.get("middleName"));
        dto.setLastName(row.get("lastName"));
        dto.setPreferredName(row.get("preferredName"));
        dto.setDeptCode(row.get("deptCode"));
        dto.setDepartmentCategoryCode(row.get("departmentCategoryCode"));
        dto.setPhoneNumber(row.get("phoneNumber"));
        dto.setManagerUserId(parseLong(row.get("managerUserId")));
        dto.setRelationshipManagerUserId(parseLong(row.get("relationshipManagerUserId")));
        dto.setUserCountry(row.get("userCountry"));
        dto.setHireDate(row.get("hireDate") == null ? null : LocalDate.parse(row.get("hireDate")));
        dto.setUserStatus(parseEnum(EmpStatus.class, row.get("userStatus")));

        if (row.get("addressLine1") != null || row.get("city") != null) {
            AddressCreateDto address = new AddressCreateDto();
            address.setAddressLine1(row.get("addressLine1"));
            address.setCity(row.get("city"));
            address.setState(row.get("state"));
            address.setCountry(row.get("country"));
            address.setPostalCode(row.get("postalCode"));
            dto.setAddress(address);
        }

        CredentialCreateDto credential = new CredentialCreateDto();
        credential.setUsername(row.get("username"));
        credential.setPassword(row.get("password"));
        credential.setRole(parseEnum(Role.class, row.get("role")));
        dto.setCredential(credential);

        return dto;
    }

    private <E extends Enum<E>> E parseEnum(Class<E> type, String value) {
        if (value == null || value.isBlank()) return null;
        return Enum.valueOf(type, value.trim().toUpperCase());
    }

    private Long parseLong(String value) {
        return (value == null || value.isBlank()) ? null : Long.valueOf(value.trim());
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
