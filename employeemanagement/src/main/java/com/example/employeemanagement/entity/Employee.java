package com.example.employeemanagement.entity;

import com.example.employeemanagement.enums.EmpStatus;
import com.example.employeemanagement.enums.UserType;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "employee")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Employee extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "user_email", nullable = false, unique = true, length = 255)
    @NotBlank(message = "Email address must not be blank")
    @Email(message = "Please provide a valid email format")
    @Size(max = 255, message = "Email address cannot exceed 255 characters")
    @Pattern(
            regexp = "^[A-Za-z0-9._%+-]+@(copart\\.com|gmail\\.com)$",
            message = "Email domain must be either @copart.com or @gmail.com"
    )
    private String userEmail;

    @Enumerated(EnumType.STRING)
    @Column(name = "user_type")
    private UserType userType;

    @Column(name = "cprt_user_ttl", length = 150)
    @Size(max = 150, message = "Job title cannot exceed 150 characters")
    private String userTitle;

    @Column(name = "first_nm", nullable = false, length = 100)
    @NotBlank(message = "First name must not be blank")
    @Size(max = 100, message = "First name cannot exceed 100 characters")
    private String firstName;

    @Column(name = "middle_nm", length = 100)
    @Size(max = 100, message = "Middle name cannot exceed 100 characters")
    private String middleName;

    @Column(name = "last_nm", nullable = false, length = 100)
    @NotBlank(message = "Last name must not be blank")
    @Size(max = 100, message = "Last name cannot exceed 100 characters")
    private String lastName;

    @Column(name = "prefd_nm", length = 100)
    @Size(max = 200, message = "Preferred name cannot exceed 200 characters")
    private String preferredName;

    @Column(name = "dept_cd", length = 10)
    @Size(max = 15, message = "Department code cannot exceed 15 characters")
    @NotBlank(message = "Department code must not be blank")
    private String deptCode;

    @Column(name = "dept_cat_cd", length = 15)
    @Size(max = 15, message = "Department category code cannot exceed 15 characters")
    private String departmentCategoryCode;

    @Column(name = "phone_num", length = 20)
    @Pattern(regexp = "^\\+?[0-9()\\-\\s]{7,20}$", message = "Please provide a valid phone number format")
    private String phoneNumber;

    @Column(name = "mgr_user_id")
    private Long managerUserId;

    @Column(name = "mgr_email", length = 255)
    @Email(message = "Please provide a valid email format")
    @Size(max = 255, message = "Email address cannot exceed 255 characters")
    @Pattern(
            regexp = "^[A-Za-z0-9._%+-]+@(copart\\.com|gmail\\.com)$",
            message = "Email domain must be either @copart.com or @gmail.com"
    )
    private String managerEmail;

    @Column(name = "rlnshp_mgr_user_id")
    private Long relationshipManagerUserId;

    @Column(name = "rlnshp_mgr_email", length = 255)
    @Email(message = "Please provide a valid email format")
    @Size(max = 255, message = "Email address cannot exceed 255 characters")
    @Pattern(
            regexp = "^[A-Za-z0-9._%+-]+@(copart\\.com|gmail\\.com)$",
            message = "Email domain must be either @copart.com or @gmail.com"
    )
    private String relationshipManagerEmail;

    @Column(name = "user_cntry", length = 3)
    @Size(min = 2, max = 3, message = "Country code must be 2 or 3 characters in length")
    private String userCountry;

    @Column(name = "hire_dt")
    @JsonFormat(pattern = "yyyy-MM-dd")
    @PastOrPresent(message = "Hire date must be in the past or present")
    private LocalDate hireDate;

    @Column(name = "user_status")
    @Enumerated(EnumType.STRING)
    private EmpStatus userStatus;
}