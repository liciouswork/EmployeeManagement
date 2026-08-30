package com.example.employeemanagement.config;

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
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final DepartmentRepository departmentRepository;
    private final TitleRepository titleRepository;
    private final EmployeeRepository employeeRepository;
    private final UserCredentialRepository userCredentialRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        // 1. Seed initial Department if not present
        if (!departmentRepository.existsByDeptCodeAndCountryCode("IT", "USA")) {
            Department itDept = Department.builder()
                    .deptCode("IT")
                    .departmentName("Information Technology")
                    .countryCode("USA")
                    .build();
            departmentRepository.save(itDept);
            log.info("Initialized default Department: IT (USA)");
        }

        // 2. Seed initial Title if not present
        if (titleRepository.findActiveByDeptCodeAndCountryCodeAndUserTitle("IT", "USA", "System Administrator").isEmpty()) {
            Title adminTitle = Title.builder()
                    .deptCode("IT")
                    .countryCode("USA")
                    .userTitle("System Administrator")
                    .build();
            titleRepository.save(adminTitle);
            log.info("Initialized default Title: System Administrator (IT - USA)");
        }

        // 3. Seed default Admin Employee and UserCredential if not present
        if (userCredentialRepository.findActiveByUsername("admin").isEmpty()) {
            // Find existing employee with admin email or create new
            Employee adminEmployee = employeeRepository.findActiveByUserEmail("admin@gmail.com")
                    .orElseGet(() -> employeeRepository.save(
                            Employee.builder()
                                    .firstName("System")
                                    .lastName("Admin")
                                    .userEmail("admin@gmail.com")
                                    .userType(UserType.FTE)
                                    .userTitle("System Administrator")
                                    .deptCode("IT")
                                    .userCountry("USA")
                                    .hireDate(LocalDate.now())
                                    .userStatus(EmpStatus.ACTIVE)
                                    .build()
                    ));

            UserCredential adminCredential = UserCredential.builder()
                    .username("arvind")
                    .password(passwordEncoder.encode("admin123"))
                    .role(Role.ADMIN)
                    .employeeUserId(adminEmployee.getUserId())
                    .build();

            userCredentialRepository.save(adminCredential);
            log.info("Initialized default ADMIN user: username='admin', password='admin123'");
        }
    }
}
