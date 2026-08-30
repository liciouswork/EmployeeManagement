package com.example.employeemanagement.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


@Entity
@Table(name = "title")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Title extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_title_department_mapping_id")
    private Long id;

    @Column(name = "cntry_cd", length = 3)
    @Size(min = 2, max = 3, message = "Country code must be 2 or 3 characters in length")
    private String countryCode;

    @Column(name = "user_ttl", length = 150)
    @NotBlank(message = "Job title must not be blank")
    @Size(max = 150, message = "Job title cannot exceed 150 characters")
    private String userTitle;

    @Column(name = "dept_cd", length = 15)
    @NotBlank(message = "Department code must not be blank")
    @Size(max = 15, message = "Department code cannot exceed 15 characters")
    private String deptCode;
}

