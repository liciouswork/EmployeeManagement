package com.example.employeemanagement.entity;

import com.example.employeemanagement.enums.Role;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "user_credential")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserCredential extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "credential_id")
    private Long credentialId;

    @Column(name = "username", nullable = false, unique = true, length = 50)
    @NotBlank(message = "Username must not be blank")
    @Size(min = 3, max = 50, message = "Username length must be between 3 and 50 characters")
    private String username;

    @Column(name = "password", nullable = false, length = 100)
    @NotBlank(message = "Password must not be blank")
    @Size(max = 100, message = "Password hash cannot exceed 100 characters")
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false)
    @NotNull(message = "Role must be specified")
    private Role role;

    @Column(name = "employee_user_id", nullable = false, unique = true)
    @NotNull(message = "Employee user identifier must be provided")
    private Long employeeUserId;
}

