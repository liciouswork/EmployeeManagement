package com.example.employeemanagement.service;

import com.example.employeemanagement.dto.batch.BatchJobStatusDto;
import com.example.employeemanagement.dto.batch.BatchUploadResponseDto;
import com.example.employeemanagement.entity.BatchUploadJob;
import com.example.employeemanagement.enums.BatchJobStatus;
import com.example.employeemanagement.exceptions.EntityNotFoundException;
import com.example.employeemanagement.exceptions.FileProcessingException;
import com.example.employeemanagement.repository.BatchUploadJobRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class DepartmentBatchUploadService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("json", "csv", "xlsx");

    private final BatchUploadJobRepository jobRepository;
    private final DepartmentBatchUploadWorker worker;
    private final ObjectMapper objectMapper;

    public BatchUploadResponseDto acceptUpload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new FileProcessingException("The provided upload file is empty");
        }
        String filename = file.getOriginalFilename();
        String extension = extensionOf(filename);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new FileProcessingException("File format not supported. Please upload a .json, .csv, or .xlsx file");
        }

        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException e) {
            throw new FileProcessingException("Unable to read uploaded file contents: " + e.getMessage(), e);
        }

        String jobId = UUID.randomUUID().toString();
        BatchUploadJob job = BatchUploadJob.builder()
                .jobId(jobId)
                .fileName(filename)
                .status(BatchJobStatus.PENDING)
                .totalRecords(0)
                .successCount(0)
                .failureCount(0)
                .submittedBy(currentUsername())
                .submittedAt(LocalDateTime.now())
                .build();
        jobRepository.save(job);

        Authentication callerAuth = SecurityContextHolder.getContext().getAuthentication();
        worker.processAsync(jobId, content, extension, callerAuth);

        return BatchUploadResponseDto.builder()
                .jobId(jobId)
                .status(BatchJobStatus.PENDING.name())
                .message("file accepted — processing in the background")
                .build();
    }

    public BatchJobStatusDto getJobStatus(String jobId) {
        BatchUploadJob job = jobRepository.findById(jobId)
                .orElseThrow(() -> new EntityNotFoundException("BatchJob", "jobId", jobId));

        List<BatchJobStatusDto.RowError> errors = job.getErrorDetails() == null
                ? List.of()
                : fromJson(job.getErrorDetails());

        return BatchJobStatusDto.builder()
                .jobId(job.getJobId())
                .fileName(job.getFileName())
                .status(job.getStatus().name())
                .totalRecords(job.getTotalRecords())
                .successCount(job.getSuccessCount())
                .failureCount(job.getFailureCount())
                .errors(errors)
                .submittedAt(job.getSubmittedAt())
                .completedAt(job.getCompletedAt())
                .build();
    }

    private String extensionOf(String filename) {
        if (filename == null || !filename.contains(".")) return "";
        return filename.substring(filename.lastIndexOf('.') + 1).toLowerCase();
    }

    private String currentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth == null ? null : auth.getName();
    }

    @SuppressWarnings("unchecked")
    private List<BatchJobStatusDto.RowError> fromJson(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<List<BatchJobStatusDto.RowError>>() {});
        } catch (Exception e) {
            log.error("failed to deserialize batch job errors, raw json: {}", json, e);
            return List.of();
        }
    }
}