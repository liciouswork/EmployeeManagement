package com.example.employeemanagement.controller;

import com.example.employeemanagement.dto.batch.BatchJobStatusDto;
import com.example.employeemanagement.dto.batch.BatchUploadResponseDto;
import com.example.employeemanagement.service.DepartmentBatchUploadService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/departments/batchupload")
@RequiredArgsConstructor
public class DepartmentBatchUploadController {

    private final DepartmentBatchUploadService departmentBatchUploadService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<BatchUploadResponseDto> uploadBatch(@RequestParam("file") MultipartFile file) {
        BatchUploadResponseDto response = departmentBatchUploadService.acceptUpload(file);
        return ResponseEntity.accepted().body(response); // 202 — accepted, not yet done
    }

    @GetMapping("/{jobId}")
    public ResponseEntity<BatchJobStatusDto> getStatus(@PathVariable String jobId) {
        return ResponseEntity.ok(departmentBatchUploadService.getJobStatus(jobId));
    }
}
