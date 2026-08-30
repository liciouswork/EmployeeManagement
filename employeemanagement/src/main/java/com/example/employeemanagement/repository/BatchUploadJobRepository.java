package com.example.employeemanagement.repository;

import com.example.employeemanagement.entity.BatchUploadJob;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BatchUploadJobRepository extends JpaRepository<BatchUploadJob, String> {
}
