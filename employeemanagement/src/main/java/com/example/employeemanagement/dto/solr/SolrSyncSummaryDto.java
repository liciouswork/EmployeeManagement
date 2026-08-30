package com.example.employeemanagement.dto.solr;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SolrSyncSummaryDto {

    private boolean success;
    private String message;
    private int totalFoundInSolr;
    private int totalProcessed;
    private int departmentsCreated;
    private int titlesCreated;
    private int employeesCreated;
    private int employeesUpdated;
    private int credentialsCreated;
    private int managersLinked;
    private List<String> errors;
    private long durationMs;
}
