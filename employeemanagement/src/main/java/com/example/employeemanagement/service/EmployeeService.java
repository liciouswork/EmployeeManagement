package com.example.employeemanagement.service;

import com.example.employeemanagement.dto.address.AddressResponseDto;
import com.example.employeemanagement.dto.employee.EmployeeResponseDto;
import com.example.employeemanagement.dto.title.TitleResponseDto;
import com.example.employeemanagement.dto.employee.EmployeeCreateRequestDto;
import com.example.employeemanagement.dto.employee.EmployeeUpdateRequestDto;
import com.example.employeemanagement.entity.Address;
import com.example.employeemanagement.entity.Employee;
import com.example.employeemanagement.entity.Title;
import com.example.employeemanagement.enums.Role;
import com.example.employeemanagement.exceptions.BusinessValidationException;
import com.example.employeemanagement.exceptions.EntityAlreadyExistsException;
import com.example.employeemanagement.exceptions.EntityNotFoundException;
import com.example.employeemanagement.mapper.AddressMapper;
import com.example.employeemanagement.mapper.EmployeeMapper;
import com.example.employeemanagement.repository.AddressRepository;
import com.example.employeemanagement.repository.EmployeeRepository;
import com.example.employeemanagement.repository.UserCredentialRepository;
import com.example.employeemanagement.specification.EmployeeSearchCriteria;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.io.PrintWriter;
import java.io.Writer;
import java.time.format.DateTimeFormatter;
import java.util.List;

import com.example.employeemanagement.aspect.TrackExecutionTime;
import static com.example.employeemanagement.specification.EmployeeSpecification.buildSpecification;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;


@Service
@RequiredArgsConstructor
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final EmployeeMapper employeeMapper;
    private final DepartmentService departmentService;
    private final TitleService titleService;

    private final AddressRepository addressRepository;
    private final AddressMapper addressMapper;
    private final UserCredentialRepository userCredentialRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserCredentialService userCredentialService;

    @Transactional
    public EmployeeResponseDto createEmployee(EmployeeCreateRequestDto dto) {
        Role callerRole = getCallerRole();
        userCredentialService.validateRoleAssignment(callerRole, dto.getCredential().getRole());

        employeeRepository.findActiveByUserEmail(dto.getUserEmail())
                .ifPresent(e -> { throw new EntityAlreadyExistsException("Employee", "userEmail", dto.getUserEmail()); });

        departmentService.getDepartmentOrThrow(dto.getDeptCode(), dto.getUserCountry());
        if (dto.getUserTitle() != null) {
            titleService.validateTitleExists(dto.getDeptCode(), dto.getUserCountry(), dto.getUserTitle());
        }
        if (dto.getManagerUserId() != null) {
            employeeRepository.findActiveByUserId(dto.getManagerUserId())
                    .orElseThrow(() -> new BusinessValidationException(
                            "managerUserId '" + dto.getManagerUserId() + "' is not an active employee"));
        }

        Employee saved = employeeRepository.save(employeeMapper.toEntity(dto));
        userCredentialService.createCredential(saved.getUserId(), dto.getCredential());

        if (dto.getAddress() != null) {
            Address address = addressMapper.toEntity(dto.getAddress(), saved.getUserId());
            addressRepository.save(address);
        }

        return buildResponseDto(saved);
    }

    private Role getCallerRole() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String authority = authentication.getAuthorities().iterator().next().getAuthority();
        return Role.valueOf(authority.replace("ROLE_", ""));
    }

    @Transactional
    public EmployeeResponseDto updateEmployee(Long userId, EmployeeUpdateRequestDto dto) {
        Employee existing = employeeRepository.findActiveByUserId(userId)
                .orElseThrow(() -> new EntityNotFoundException("Employee", "userId", userId));

        if (dto.getUserEmail() != null) {
            employeeRepository.findActiveByUserEmail(dto.getUserEmail())
                    .filter(e -> !e.getUserId().equals(userId))
                    .ifPresent(e -> {
                        throw new EntityAlreadyExistsException("Employee", "userEmail", dto.getUserEmail());
                    });
        }

        if (dto.getDeptCode() != null) {
            String country = dto.getUserCountry() != null ? dto.getUserCountry() : existing.getUserCountry();
            departmentService.getDepartmentOrThrow(dto.getDeptCode(), country);
        }

        // Validate title against composite key (dept, country, title)
        String effectiveTitle = dto.getUserTitle() != null ? dto.getUserTitle() : existing.getUserTitle();
        String effectiveDeptCode = dto.getDeptCode() != null ? dto.getDeptCode() : existing.getDeptCode();
        String effectiveCountry = dto.getUserCountry() != null ? dto.getUserCountry() : existing.getUserCountry();

        if (dto.getUserTitle() != null || dto.getDeptCode() != null || dto.getUserCountry() != null) {
            titleService.validateTitleExists(effectiveDeptCode, effectiveCountry, effectiveTitle);
        }

        if (dto.getManagerUserId() != null) {
            employeeRepository.findActiveByUserId(dto.getManagerUserId())
                    .orElseThrow(() -> new BusinessValidationException(
                            "managerUserId '" + dto.getManagerUserId() + "' is not an active employee"));
        }

        employeeMapper.updateEntityFromDto(dto, existing);
        Employee saved = employeeRepository.save(existing);

        if (dto.getAddress() != null) {
            Address address = addressRepository.findActiveByUserId(userId)
                    .orElseGet(() -> addressMapper.toEntity(dto.getAddress(), userId));
            address.setAddressLine1(dto.getAddress().getAddressLine1());
            address.setCity(dto.getAddress().getCity());
            address.setState(dto.getAddress().getState());
            address.setCountry(dto.getAddress().getCountry());
            address.setPostalCode(dto.getAddress().getPostalCode());
            addressRepository.save(address);
        }
        return buildResponseDto(saved);
    }

    @Transactional
    public void deleteEmployee(Long userId) {
        employeeRepository.findActiveByUserId(userId)
                .orElseThrow(() -> new EntityNotFoundException("Employee", "userId", userId));
        employeeRepository.softDelete(userId);
        addressRepository.softDeleteByUserId(userId);
        userCredentialService.softDeleteCredential(userId);
    }

    public EmployeeResponseDto getEmployee(Long userId) {
        Employee employee = employeeRepository.findActiveByUserId(userId)
                .orElseThrow(() -> new EntityNotFoundException("Employee", "userId", userId));
        return buildResponseDto(employee);
    }

    @TrackExecutionTime(value = "Employee Search with Specification", slowThresholdMs = 200)
    public Page<EmployeeResponseDto> searchEmployees(EmployeeSearchCriteria criteria, Pageable pageable) {
        Specification<Employee> spec = buildSpecification(criteria);
        return employeeRepository.findAll(spec, pageable).map(this::buildResponseDto);
    }

    public TitleResponseDto getEmployeeTitleDetails(Long userId) {
        Employee emp = employeeRepository.findActiveByUserId(userId)
                .orElseThrow(() -> new EntityNotFoundException("Employee", "userId", userId));
        Title title = titleService.getTitleOrThrow(emp.getDeptCode(), emp.getUserCountry(), emp.getUserTitle());
        TitleResponseDto dto = new TitleResponseDto();
        BeanUtils.copyProperties(title, dto);
        dto.setDepartmentName(departmentService.getDepartmentOrThrow(emp.getDeptCode(), emp.getUserCountry()).getDepartmentName());
        return dto;
    }

    private static final String[] CSV_HEADERS = {
            "userId", "userEmail", "userType", "userTitle", "firstName", "middleName", "lastName",
            "preferredName", "deptCode", "departmentName", "phoneNumber",
            "managerUserId", "managerName", "managerEmail",
            "relationshipManagerUserId", "relationshipManagerName",
            "userCountry", "hireDate", "userStatus",
            "addressLine1", "city", "state", "country", "postalCode"
    };

    @TrackExecutionTime(value = "Export Employees to CSV", slowThresholdMs = 300)
    public void writeEmployeesCsv(EmployeeSearchCriteria criteria, java.io.Writer writer) throws java.io.IOException {
        Specification<Employee> spec = buildSpecification(criteria);
        List<Employee> employees = employeeRepository.findAll(spec);

        writer.write(String.join(",", CSV_HEADERS));
        writer.write("\n");

        for (Employee employee : employees) {
            EmployeeResponseDto dto = buildResponseDto(employee);
            AddressResponseDto address = dto.getAddress();

            String[] values = {
                    csvValue(dto.getUserId()),
                    csvValue(dto.getUserEmail()),
                    csvValue(dto.getUserType()),
                    csvValue(dto.getUserTitle()),
                    csvValue(dto.getFirstName()),
                    csvValue(dto.getMiddleName()),
                    csvValue(dto.getLastName()),
                    csvValue(dto.getPreferredName()),
                    csvValue(dto.getDeptCode()),
                    csvValue(dto.getDepartmentName()),
                    csvValue(dto.getPhoneNumber()),
                    csvValue(dto.getManagerUserId()),
                    csvValue(dto.getManagerName()),
                    csvValue(dto.getManagerEmail()),
                    csvValue(dto.getRelationshipManagerUserId()),
                    csvValue(dto.getRelationshipManagerName()),
                    csvValue(dto.getUserCountry()),
                    csvValue(dto.getHireDate()),
                    csvValue(dto.getUserStatus()),
                    csvValue(address == null ? null : address.getAddressLine1()),
                    csvValue(address == null ? null : address.getCity()),
                    csvValue(address == null ? null : address.getState()),
                    csvValue(address == null ? null : address.getCountry()),
                    csvValue(address == null ? null : address.getPostalCode())
            };
            writer.write(String.join(",", values));
            writer.write("\n");
        }
        writer.flush();
    }

    private String csvValue(Object value) {
        if (value == null) return "";
        String s = value.toString();
        if (s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    @TrackExecutionTime(value = "Export Employees to Excel (.xlsx)", slowThresholdMs = 500)
    public void writeEmployeesExcel(EmployeeSearchCriteria criteria, java.io.OutputStream outputStream) throws java.io.IOException {
        Specification<Employee> spec = buildSpecification(criteria);
        List<Employee> employees = employeeRepository.findAll(spec);

        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Employees");

            CellStyle headerStyle = workbook.createCellStyle();
            Font boldFont = workbook.createFont();
            boldFont.setBold(true);
            headerStyle.setFont(boldFont);

            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < CSV_HEADERS.length; i++) {
                var cell = headerRow.createCell(i);
                cell.setCellValue(CSV_HEADERS[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowIdx = 1;
            for (Employee employee : employees) {
                EmployeeResponseDto dto = buildResponseDto(employee);
                AddressResponseDto address = dto.getAddress();

                String[] values = {
                        excelValue(dto.getUserId()), excelValue(dto.getUserEmail()),
                        excelValue(dto.getUserType()), excelValue(dto.getUserTitle()),
                        excelValue(dto.getFirstName()), excelValue(dto.getMiddleName()),
                        excelValue(dto.getLastName()), excelValue(dto.getPreferredName()),
                        excelValue(dto.getDeptCode()), excelValue(dto.getDepartmentName()),
                        excelValue(dto.getPhoneNumber()), excelValue(dto.getManagerUserId()),
                        excelValue(dto.getManagerName()), excelValue(dto.getManagerEmail()),
                        excelValue(dto.getRelationshipManagerUserId()), excelValue(dto.getRelationshipManagerName()),
                        excelValue(dto.getUserCountry()), excelValue(dto.getHireDate()),
                        excelValue(dto.getUserStatus()),
                        excelValue(address == null ? null : address.getAddressLine1()),
                        excelValue(address == null ? null : address.getCity()),
                        excelValue(address == null ? null : address.getState()),
                        excelValue(address == null ? null : address.getCountry()),
                        excelValue(address == null ? null : address.getPostalCode())
                };

                Row row = sheet.createRow(rowIdx++);
                for (int i = 0; i < values.length; i++)
                    row.createCell(i).setCellValue(values[i]);
            }

            for (int i = 0; i < CSV_HEADERS.length; i++) sheet.autoSizeColumn(i);
            workbook.write(outputStream);
        }
    }

    private String excelValue(Object value) {
        return value == null ? "" : value.toString();
    }

    private EmployeeResponseDto buildResponseDto(Employee employee) {
        String departmentName = departmentService.getDepartmentOrThrow(employee.getDeptCode(), employee.getUserCountry()).getDepartmentName();
        String managerName = null, managerEmail = null;
        if (employee.getManagerUserId() != null) {
            Employee mgr = employeeRepository.findActiveByUserId(employee.getManagerUserId()).orElse(null);
            if (mgr != null) {
                managerName = mgr.getFirstName() + " " + mgr.getLastName();
                managerEmail = mgr.getUserEmail();
            }
        }

        String relationshipManagerName = null;
        if (employee.getRelationshipManagerUserId() != null) {
            Employee rm = employeeRepository.findActiveByUserId(employee.getRelationshipManagerUserId()).orElse(null);
            if (rm != null) {
                relationshipManagerName = rm.getFirstName() + " " + rm.getLastName();}
        }

        AddressResponseDto address = addressRepository.findActiveByUserId(employee.getUserId())
                .map(addressMapper::toResponseDto)
                .orElse(null);

        return employeeMapper.toResponseDto(employee, departmentName, managerName, managerEmail, relationshipManagerName, address);
    }
}
