package com.example.employeemanagement.enums;

import org.apache.poi.UnsupportedFileFormatException;

public enum FileFormat {
    CSV, JSON, XLSX;

    public static FileFormat fromFilename(String filename) {
        if (filename == null) throw new IllegalArgumentException("Filename must not be null");
        String lower = filename.toLowerCase();
        if (lower.endsWith(".csv")) return CSV;
        if (lower.endsWith(".json")) return JSON;
        if (lower.endsWith(".xlsx") || lower.endsWith(".xls")) return XLSX;
        throw new IllegalArgumentException("Unsupported file format for: " + filename);
    }
}
