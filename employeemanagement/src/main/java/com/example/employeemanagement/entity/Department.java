package com.example.employeemanagement.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "department",
        uniqueConstraints = @UniqueConstraint(name = "uk_dept_cd_cntry_cd", columnNames = {"dept_cd", "cntry_cd"}))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Department extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "dept_id")
    private Long deptId;

    @Column(name = "dept_cd", length = 15)
    @NotBlank(message = "Department code must not be blank")
    @Size(max = 15, message = "Department code cannot exceed 15 characters")
    private String deptCode;

    @Column(name = "cntry_cd", length = 3)
    @NotBlank(message = "Country code is required")
    @Size(min = 2, max = 3, message = "Country code must be 2 or 3 characters in length")
    private String countryCode;

    @Column(name = "dept_nm", length = 150)
    @NotBlank(message = "Department name must not be blank")
    @Size(max = 150, message = "Department name cannot exceed 150 characters")
    private String departmentName;
}

