package com.example.employeemanagement.service;

import com.example.employeemanagement.aspect.TrackExecutionTime;
import com.example.employeemanagement.dto.solr.SolrQueryResponseDto;
import com.example.employeemanagement.dto.solr.SolrSyncSummaryDto;
import com.example.employeemanagement.dto.solr.SolrUserDocDto;
import com.example.employeemanagement.entity.Department;
import com.example.employeemanagement.entity.Employee;
import com.example.employeemanagement.entity.Title;
import com.example.employeemanagement.entity.UserCredential;
import com.example.employeemanagement.enums.EmpStatus;
import com.example.employeemanagement.enums.Role;
import com.example.employeemanagement.enums.UserType;
import com.example.employeemanagement.repository.DepartmentRepository;
import com.example.employeemanagement.repository.EmployeeRepository;
import com.example.employeemanagement.repository.TitleRepository;
import com.example.employeemanagement.repository.UserCredentialRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;
import java.util.regex.Pattern;

// Syncs user access data from Copart Solr QA cluster into local database tables
@Slf4j
@Service
@RequiredArgsConstructor
public class SolrUserSyncService {

    private static final Pattern PHONE_PATTERN = Pattern.compile("^\\+?[0-9()\\-\\s]{7,20}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9._%+-]+@(copart\\.com|gmail\\.com)$");

    private final WebClient webClient;
    private final DepartmentRepository departmentRepository;
    private final TitleRepository titleRepository;
    private final EmployeeRepository employeeRepository;
    private final UserCredentialRepository userCredentialRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${solr.user-access.base-url:https://c-solr-qa.copart.com/solr/c_qa04_user_access}")
    private String solrBaseUrl;

    @Value("${solr.user-access.default-rows:3000}")
    private int defaultRows;

    // Calls Solr QA API and ingests responses into local tables
    @TrackExecutionTime(value = "Solr User Sync Ingestion", slowThresholdMs = 2000)
    public SolrSyncSummaryDto syncUsersFromSolr(Integer rowsLimit, Boolean syncManagers) {
        int rows = (rowsLimit != null && rowsLimit > 0) ? rowsLimit : defaultRows;
        boolean resolveManagers = (syncManagers == null || syncManagers);

        long start = System.currentTimeMillis();
        log.info("Starting Solr User Access Ingestion from base URL: {} with rows={}", solrBaseUrl, rows);

        SolrQueryResponseDto solrResponse;
        try {
            solrResponse = fetchSolrUsers(rows);
        } catch (Exception e) {
            log.error("Failed to fetch documents from Solr API: {}", e.getMessage(), e);
            return SolrSyncSummaryDto.builder()
                    .success(false)
                    .message("Failed to fetch documents from Solr: " + e.getMessage())
                    .errors(List.of(e.getMessage()))
                    .durationMs(System.currentTimeMillis() - start)
                    .build();
        }

        if (solrResponse == null || solrResponse.getResponse() == null || solrResponse.getResponse().getDocs() == null) {
            log.warn("Solr returned empty or null document list");
            return SolrSyncSummaryDto.builder()
                    .success(true)
                    .message("Solr returned 0 documents")
                    .totalFoundInSolr(0)
                    .totalProcessed(0)
                    .durationMs(System.currentTimeMillis() - start)
                    .build();
        }

        List<SolrUserDocDto> docs = solrResponse.getResponse().getDocs();
        int totalFound = solrResponse.getResponse().getNumFound();
        log.info("Received {} Solr docs (numFound in Solr: {})", docs.size(), totalFound);

        SolrSyncSummaryDto summary = processSolrDocuments(docs, resolveManagers);
        summary.setTotalFoundInSolr(totalFound);
        summary.setDurationMs(System.currentTimeMillis() - start);
        summary.setSuccess(true);
        summary.setMessage("Successfully synchronized " + summary.getTotalProcessed() + " user records from Solr");

        log.info("Solr Ingestion Complete in {} ms: {} employees created, {} updated, {} depts created, {} titles created, {} credentials created, {} managers linked",
                summary.getDurationMs(), summary.getEmployeesCreated(), summary.getEmployeesUpdated(),
                summary.getDepartmentsCreated(), summary.getTitlesCreated(), summary.getCredentialsCreated(),
                summary.getManagersLinked());

        return summary;
    }

    // Fetch users from Solr QA select endpoint via WebClient
    public SolrQueryResponseDto fetchSolrUsers(int rows) {
        String selectUrl = solrBaseUrl.endsWith("/") ? solrBaseUrl + "select" : solrBaseUrl + "/select";

        return webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .scheme("https")
                        .host("c-solr-qa.copart.com")
                        .path("/solr/c_qa04_user_access/select")
                        .queryParam("q", "*:*")
                        .queryParam("q.op", "OR")
                        .queryParam("indent", "true")
                        .queryParam("rows", rows)
                        .queryParam("fq", "doc_type:user")
                        .queryParam("fq", "-user_status:TERMINATED")
                        .queryParam("wt", "json")
                        .build())
                .retrieve()
                .bodyToMono(SolrQueryResponseDto.class)
                .block();
    }

    // Process Solr documents: Pass 1 (Entities & Credentials), Pass 2 (Manager Resolution)
    @Transactional
    public SolrSyncSummaryDto processSolrDocuments(List<SolrUserDocDto> docs, boolean resolveManagers) {
        int deptsCreated = 0;
        int titlesCreated = 0;
        int employeesCreated = 0;
        int employeesUpdated = 0;
        int credentialsCreated = 0;
        int managersLinked = 0;
        List<String> errors = new ArrayList<>();

        // Cache existing departments and titles in memory to prevent repeated DB lookups
        Set<String> existingDeptKeys = new HashSet<>();
        departmentRepository.findAll().forEach(d -> existingDeptKeys.add(d.getDeptCode() + "#" + d.getCountryCode()));

        Set<String> existingTitleKeys = new HashSet<>();
        titleRepository.findAll().forEach(t -> existingTitleKeys.add(t.getDeptCode() + "#" + t.getCountryCode() + "#" + t.getUserTitle()));

        // In-memory mapping of email -> Employee for fast manager resolution
        Map<String, Employee> emailToEmployeeMap = new HashMap<>();

        // PASS 1: Ingest Departments, Titles, Employees, Credentials
        for (int i = 0; i < docs.size(); i++) {
            SolrUserDocDto doc = docs.get(i);
            try {
                String email = sanitizeEmail(doc.getUserEmail());
                if (!StringUtils.hasText(email) || !EMAIL_PATTERN.matcher(email).matches()) {
                    errors.add("Row " + (i + 1) + ": Skipped invalid email '" + doc.getUserEmail() + "'");
                    continue;
                }

                String countryCode = sanitizeCountry(doc.getUserCountryCode());
                String deptCode = sanitizeDeptCode(doc.getUserDepartmentCode());
                String deptName = sanitizeDeptName(doc.getUserDepartmentName(), deptCode);
                String titleStr = sanitizeTitle(doc.getUserTitle());

                // Auto-create Department if missing
                String deptKey = deptCode + "#" + countryCode;
                if (!existingDeptKeys.contains(deptKey)) {
                    Department dept = Department.builder()
                            .deptCode(deptCode)
                            .countryCode(countryCode)
                            .departmentName(deptName)
                            .build();
                    dept.setStatus('A');
                    departmentRepository.save(dept);
                    existingDeptKeys.add(deptKey);
                    deptsCreated++;
                }

                // Auto-create Title if missing
                String titleKey = deptCode + "#" + countryCode + "#" + titleStr;
                if (!existingTitleKeys.contains(titleKey)) {
                    Title title = Title.builder()
                            .deptCode(deptCode)
                            .countryCode(countryCode)
                            .userTitle(titleStr)
                            .build();
                    title.setStatus('A');
                    titleRepository.save(title);
                    existingTitleKeys.add(titleKey);
                    titlesCreated++;
                }

                // Upsert Employee
                Optional<Employee> existingOpt = employeeRepository.findActiveByUserEmail(email);
                Employee employee;
                boolean isNew = false;

                if (existingOpt.isPresent()) {
                    employee = existingOpt.get();
                    employeesUpdated++;
                } else {
                    employee = new Employee();
                    employee.setUserEmail(email);
                    employee.setStatus('A');
                    isNew = true;
                    employeesCreated++;
                }

                // Map Employee Fields
                employee.setFirstName(sanitizeName(doc.getUserFirstName(), email.split("@")[0]));
                employee.setLastName(sanitizeName(doc.getUserLastName(), "User"));
                employee.setMiddleName(StringUtils.hasText(doc.getUserMiddleName()) ? doc.getUserMiddleName().trim() : null);
                employee.setPreferredName(StringUtils.hasText(doc.getUserPreferredName()) ? doc.getUserPreferredName().trim() : null);
                employee.setDeptCode(deptCode);
                employee.setDepartmentCategoryCode(StringUtils.hasText(doc.getUserDepartmentCategoryCode()) ? doc.getUserDepartmentCategoryCode().trim() : "CORP");
                employee.setUserCountry(countryCode);
                employee.setUserTitle(titleStr);
                employee.setUserType(parseUserType(doc.getUserTypeCode(), doc.getUserTypeDesc()));
                employee.setUserStatus(parseEmpStatus(doc.getUserStatus()));
                employee.setHireDate(parseHireDate(doc.getUserStartDateUtc()));

                String phone = sanitizePhoneNumber(doc.getUserPhoneNumber());
                if (phone != null) {
                    employee.setPhoneNumber(phone);
                }

                String mgrEmail = sanitizeEmail(doc.getUserManagerEmail());
                if (StringUtils.hasText(mgrEmail) && EMAIL_PATTERN.matcher(mgrEmail).matches()) {
                    employee.setManagerEmail(mgrEmail);
                }

                Employee savedEmp = employeeRepository.save(employee);
                emailToEmployeeMap.put(email.toLowerCase(), savedEmp);

                // Create UserCredential if not existing
                if (userCredentialRepository.findActiveByEmployeeUserId(savedEmp.getUserId()).isEmpty()) {
                    String baseUsername = StringUtils.hasText(doc.getUserAccountName())
                            ? doc.getUserAccountName().trim().toLowerCase()
                            : email.split("@")[0].toLowerCase();
                    baseUsername = baseUsername.replaceAll("[^a-zA-Z0-9._-]", "");
                    if (baseUsername.length() < 3) {
                        baseUsername = "usr_" + savedEmp.getUserId();
                    }
                    if (baseUsername.length() > 50) {
                        baseUsername = baseUsername.substring(0, 50);
                    }

                    String finalUsername = resolveUniqueUsername(baseUsername, savedEmp.getUserId());
                    Role role = inferRole(titleStr, doc.getUserTypeCode());

                    UserCredential credential = UserCredential.builder()
                            .username(finalUsername)
                            .password(passwordEncoder.encode("Welcome123!"))
                            .role(role)
                            .employeeUserId(savedEmp.getUserId())
                            .build();
                    credential.setStatus('A');
                    userCredentialRepository.save(credential);
                    credentialsCreated++;
                }

            } catch (Exception e) {
                log.warn("Error processing Solr doc at index {}: {}", i, e.getMessage());
                errors.add("Row " + (i + 1) + " (" + doc.getUserEmail() + "): " + e.getMessage());
            }
        }

        // PASS 2: Resolve Manager IDs using in-memory and DB lookups
        if (resolveManagers) {
            for (SolrUserDocDto doc : docs) {
                String email = sanitizeEmail(doc.getUserEmail());
                String mgrEmail = sanitizeEmail(doc.getUserManagerEmail());

                if (StringUtils.hasText(email) && StringUtils.hasText(mgrEmail)) {
                    Employee emp = emailToEmployeeMap.get(email.toLowerCase());
                    if (emp == null) {
                        emp = employeeRepository.findActiveByUserEmail(email).orElse(null);
                    }

                    if (emp != null) {
                        Employee mgr = emailToEmployeeMap.get(mgrEmail.toLowerCase());
                        if (mgr == null) {
                            mgr = employeeRepository.findActiveByUserEmail(mgrEmail).orElse(null);
                        }

                        if (mgr != null && !Objects.equals(emp.getUserId(), mgr.getUserId())) {
                            if (!Objects.equals(emp.getManagerUserId(), mgr.getUserId())) {
                                emp.setManagerUserId(mgr.getUserId());
                                emp.setManagerEmail(mgr.getUserEmail());
                                employeeRepository.save(emp);
                                managersLinked++;
                            }
                        }
                    }
                }
            }
        }

        return SolrSyncSummaryDto.builder()
                .totalProcessed(employeesCreated + employeesUpdated)
                .departmentsCreated(deptsCreated)
                .titlesCreated(titlesCreated)
                .employeesCreated(employeesCreated)
                .employeesUpdated(employeesUpdated)
                .credentialsCreated(credentialsCreated)
                .managersLinked(managersLinked)
                .errors(errors)
                .build();
    }

    private String sanitizeEmail(String email) {
        return (email != null) ? email.trim().toLowerCase() : null;
    }

    private String sanitizeCountry(String country) {
        if (!StringUtils.hasText(country)) return "USA";
        String trimmed = country.trim().toUpperCase();
        return trimmed.length() > 3 ? trimmed.substring(0, 3) : (trimmed.length() < 2 ? "USA" : trimmed);
    }

    private String sanitizeDeptCode(String code) {
        if (!StringUtils.hasText(code)) return "GEN";
        String trimmed = code.trim().toUpperCase();
        return trimmed.length() > 10 ? trimmed.substring(0, 10) : trimmed;
    }

    private String sanitizeDeptName(String name, String fallbackCode) {
        if (StringUtils.hasText(name)) {
            String trimmed = name.trim();
            return trimmed.length() > 100 ? trimmed.substring(0, 100) : trimmed;
        }
        return fallbackCode;
    }

    private String sanitizeTitle(String title) {
        if (!StringUtils.hasText(title)) return "Staff";
        String trimmed = title.trim();
        return trimmed.length() > 150 ? trimmed.substring(0, 150) : trimmed;
    }

    private String sanitizeName(String name, String fallback) {
        if (StringUtils.hasText(name)) {
            String trimmed = name.trim();
            return trimmed.length() > 100 ? trimmed.substring(0, 100) : trimmed;
        }
        return fallback.length() > 100 ? fallback.substring(0, 100) : fallback;
    }

    private String sanitizePhoneNumber(String phone) {
        if (!StringUtils.hasText(phone)) return null;
        String trimmed = phone.trim();
        if ("+".equals(trimmed) || trimmed.length() < 7 || trimmed.length() > 20) return null;
        return PHONE_PATTERN.matcher(trimmed).matches() ? trimmed : null;
    }

    private UserType parseUserType(String code, String desc) {
        String combined = ((code != null ? code : "") + " " + (desc != null ? desc : "")).toUpperCase();
        if (combined.contains("INTERN")) return UserType.INTERN;
        if (combined.contains("CONTRACT") || combined.contains("TEMP") || combined.contains("VENDOR") || combined.contains("CONSULTANT")) {
            return UserType.CONTRACTOR;
        }
        return UserType.FTE;
    }

    private EmpStatus parseEmpStatus(String status) {
        if (!StringUtils.hasText(status)) return EmpStatus.ACTIVE;
        String s = status.trim().toUpperCase();
        if (s.contains("TERMINAT")) return EmpStatus.TERMINATED;
        if (s.contains("INACT") || s.contains("LEAVE") || s.contains("SUSPEND")) return EmpStatus.INACTIVE;
        if (s.contains("ONBOARD")) return EmpStatus.ONBOARDING_IN_PROGRESS;
        return EmpStatus.ACTIVE;
    }

    private LocalDate parseHireDate(String dateStr) {
        if (!StringUtils.hasText(dateStr)) return LocalDate.now();
        try {
            LocalDate date;
            if (dateStr.contains("T")) {
                date = Instant.parse(dateStr.trim()).atZone(ZoneOffset.UTC).toLocalDate();
            } else {
                date = LocalDate.parse(dateStr.substring(0, Math.min(10, dateStr.length())));
            }
            if (date.isAfter(LocalDate.now())) {
                return LocalDate.now();
            }
            return date;
        } catch (Exception e) {
            return LocalDate.now();
        }
    }

    private Role inferRole(String title, String userType) {
        if (StringUtils.hasText(title)) {
            String lower = title.toLowerCase();
            if (lower.contains("manager") || lower.contains("director") || lower.contains("lead")
                    || lower.contains("head") || lower.contains("vp") || lower.contains("chief")) {
                return Role.MANAGER;
            }
        }
        return Role.EMPLOYEE;
    }

    private String resolveUniqueUsername(String baseUsername, Long userId) {
        Optional<UserCredential> existing = userCredentialRepository.findActiveByUsername(baseUsername);
        if (existing.isEmpty()) {
            return baseUsername;
        }
        String candidate = baseUsername + "_" + userId;
        if (candidate.length() > 50) {
            candidate = candidate.substring(0, 50);
        }
        return candidate;
    }
}
