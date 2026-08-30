package com.example.employeemanagement.controller;

import com.example.employeemanagement.dto.solr.SolrSyncSummaryDto;
import com.example.employeemanagement.service.SolrUserSyncService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

// Controller for synchronizing user data from Copart Solr QA cluster
@RestController
@RequestMapping("/solr")
@RequiredArgsConstructor
public class SolrUserController {

    private final SolrUserSyncService solrUserSyncService;

    @PostMapping("/sync-users")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> syncUsersPost(
            @RequestParam(value = "rows", required = false, defaultValue = "3000") Integer rows,
            @RequestParam(value = "syncManagers", required = false, defaultValue = "true") Boolean syncManagers) {

        SolrSyncSummaryDto summary = solrUserSyncService.syncUsersFromSolr(rows, syncManagers);

        Map<String, Object> response = new HashMap<>();
        response.put("success", summary.isSuccess());
        response.put("message", summary.getMessage());
        response.put("data", summary);
        response.put("errors", summary.getErrors() != null && !summary.getErrors().isEmpty() ? summary.getErrors() : null);
        response.put("timestamp", LocalDateTime.now());

        return ResponseEntity.ok(response);
    }

    @GetMapping("/sync-users")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> syncUsersGet(
            @RequestParam(value = "rows", required = false, defaultValue = "3000") Integer rows,
            @RequestParam(value = "syncManagers", required = false, defaultValue = "true") Boolean syncManagers) {
        return syncUsersPost(rows, syncManagers);
    }
}
