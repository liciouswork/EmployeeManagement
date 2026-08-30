package com.example.employeemanagement.service;

import com.example.employeemanagement.dto.solr.SolrSyncSummaryDto;
import com.example.employeemanagement.dto.solr.SolrUserDocDto;
import com.example.employeemanagement.entity.Department;
import com.example.employeemanagement.entity.Employee;
import com.example.employeemanagement.entity.Title;
import com.example.employeemanagement.entity.UserCredential;
import com.example.employeemanagement.enums.EmpStatus;
import com.example.employeemanagement.enums.UserType;
import com.example.employeemanagement.repository.DepartmentRepository;
import com.example.employeemanagement.repository.EmployeeRepository;
import com.example.employeemanagement.repository.TitleRepository;
import com.example.employeemanagement.repository.UserCredentialRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class SolrUserSyncServiceTest {

    @Mock
    private WebClient webClient;

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private TitleRepository titleRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private UserCredentialRepository userCredentialRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private SolrUserSyncService solrUserSyncService;

    @BeforeEach
    void setUp() {
        lenient().when(departmentRepository.findAll()).thenReturn(Collections.emptyList());
        lenient().when(titleRepository.findAll()).thenReturn(Collections.emptyList());
        lenient().when(passwordEncoder.encode(anyString())).thenReturn("$2a$10$hashedPassword");
    }

    @Test
    void testProcessSolrDocuments_createsAllEntitiesSuccessfully() {
        SolrUserDocDto doc = SolrUserDocDto.builder()
                .id("user|USA17282")
                .copartId("USA17282")
                .userEmail("alice.engineer@copart.com")
                .userFirstName("Alice")
                .userLastName("Engineer")
                .userDepartmentCode("TECH")
                .userDepartmentName("Technology")
                .userCountryCode("USA")
                .userTypeCode("FTE")
                .userTitle("Software Architect")
                .userPhoneNumber("+1-214-555-0100")
                .userStartDateUtc("2024-01-15T00:00:00Z")
                .userStatus("ACTIVE")
                .userAccountName("aengineer")
                .build();

        when(employeeRepository.findActiveByUserEmail("alice.engineer@copart.com")).thenReturn(Optional.empty());

        when(employeeRepository.save(any(Employee.class))).thenAnswer(invocation -> {
            Employee emp = invocation.getArgument(0);
            emp.setUserId(101L);
            return emp;
        });

        when(userCredentialRepository.findActiveByEmployeeUserId(101L)).thenReturn(Optional.empty());
        when(userCredentialRepository.findActiveByUsername("aengineer")).thenReturn(Optional.empty());

        SolrSyncSummaryDto summary = solrUserSyncService.processSolrDocuments(List.of(doc), false);

        assertNotNull(summary);
        assertEquals(1, summary.getTotalProcessed());
        assertEquals(1, summary.getEmployeesCreated());
        assertEquals(1, summary.getDepartmentsCreated());
        assertEquals(1, summary.getTitlesCreated());
        assertEquals(1, summary.getCredentialsCreated());
        assertTrue(summary.getErrors().isEmpty());

        verify(departmentRepository, times(1)).save(any(Department.class));
        verify(titleRepository, times(1)).save(any(Title.class));
        verify(userCredentialRepository, times(1)).save(any(UserCredential.class));
    }

    @Test
    void testProcessSolrDocuments_resolvesManagerInPass2() {
        SolrUserDocDto managerDoc = SolrUserDocDto.builder()
                .userEmail("bob.manager@copart.com")
                .userFirstName("Bob")
                .userLastName("Manager")
                .userDepartmentCode("TECH")
                .userCountryCode("USA")
                .userTitle("Engineering Director")
                .build();

        SolrUserDocDto employeeDoc = SolrUserDocDto.builder()
                .userEmail("alice.engineer@copart.com")
                .userFirstName("Alice")
                .userLastName("Engineer")
                .userDepartmentCode("TECH")
                .userCountryCode("USA")
                .userTitle("Software Engineer")
                .userManagerEmail("bob.manager@copart.com")
                .build();

        Employee managerEntity = Employee.builder()
                .userId(200L)
                .userEmail("bob.manager@copart.com")
                .firstName("Bob")
                .lastName("Manager")
                .build();

        Employee employeeEntity = Employee.builder()
                .userId(101L)
                .userEmail("alice.engineer@copart.com")
                .firstName("Alice")
                .lastName("Engineer")
                .build();

        when(employeeRepository.findActiveByUserEmail("bob.manager@copart.com")).thenReturn(Optional.of(managerEntity));
        when(employeeRepository.findActiveByUserEmail("alice.engineer@copart.com")).thenReturn(Optional.of(employeeEntity));

        when(employeeRepository.save(any(Employee.class))).thenAnswer(inv -> inv.getArgument(0));

        SolrSyncSummaryDto summary = solrUserSyncService.processSolrDocuments(List.of(managerDoc, employeeDoc), true);

        assertEquals(2, summary.getTotalProcessed());
        assertEquals(1, summary.getManagersLinked());
        assertEquals(200L, employeeEntity.getManagerUserId());
    }

    @Test
    void testProcessSolrDocuments_skipsInvalidEmail() {
        SolrUserDocDto invalidDoc = SolrUserDocDto.builder()
                .userEmail("invalid-email-format")
                .userFirstName("Fake")
                .userLastName("User")
                .build();

        SolrSyncSummaryDto summary = solrUserSyncService.processSolrDocuments(List.of(invalidDoc), false);

        assertEquals(0, summary.getTotalProcessed());
        assertEquals(1, summary.getErrors().size());
        assertTrue(summary.getErrors().get(0).contains("Skipped invalid email"));
    }
}
