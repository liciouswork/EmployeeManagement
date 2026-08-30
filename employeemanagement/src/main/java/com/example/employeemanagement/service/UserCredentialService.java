package com.example.employeemanagement.service;

import com.example.employeemanagement.dto.credential.CredentialCreateDto;
import com.example.employeemanagement.entity.UserCredential;
import com.example.employeemanagement.enums.Role;
import com.example.employeemanagement.exceptions.EntityAlreadyExistsException;
import com.example.employeemanagement.exceptions.EntityNotFoundException;
import com.example.employeemanagement.exceptions.UnauthorizedRoleAssignmentException;
import com.example.employeemanagement.repository.UserCredentialRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserCredentialService {

    private final UserCredentialRepository userCredentialRepository;
    private final PasswordEncoder passwordEncoder;

    // Creates the credential row for a newly created employee
    @Transactional
    public void createCredential(Long employeeUserId, CredentialCreateDto dto) {
        if (userCredentialRepository.findActiveByEmployeeUserId(employeeUserId).isPresent()) {
            throw new EntityAlreadyExistsException("UserCredential", "employeeUserId", employeeUserId);
        }

        userCredentialRepository.findActiveByUsername(dto.getUsername())
                .ifPresent(c -> { throw new EntityAlreadyExistsException("UserCredential", "username", dto.getUsername()); });

        UserCredential credential = UserCredential.builder()
                .employeeUserId(employeeUserId)
                .username(dto.getUsername())
                .password(passwordEncoder.encode(dto.getPassword()))
                .role(dto.getRole())
                .build();

        userCredentialRepository.save(credential);
    }

    @Transactional
    public void updateRole(Long employeeUserId, Role newRole) {
        Role callerRole = getCallerRole();
        if (callerRole == Role.MANAGER && newRole != Role.EMPLOYEE) {
            throw new UnauthorizedRoleAssignmentException("Managers are only permitted to assign the EMPLOYEE role");
        }

        UserCredential credential = userCredentialRepository.findActiveByEmployeeUserId(employeeUserId)
                .orElseThrow(() -> new EntityNotFoundException("UserCredential", "employeeUserId", employeeUserId));

        credential.setRole(newRole);
        userCredentialRepository.save(credential);
    }

    @Transactional
    public void softDeleteCredential(Long employeeUserId) {
        userCredentialRepository.softDeleteByEmployeeUserId(employeeUserId);
    }

    public void validateRoleAssignment(Role callerRole, Role requestedRole) {
        if (callerRole == Role.MANAGER && requestedRole != Role.EMPLOYEE) {
            throw new UnauthorizedRoleAssignmentException("Managers are only permitted to assign the EMPLOYEE role");
        }
    }

    private Role getCallerRole() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String authority = authentication.getAuthorities().iterator().next().getAuthority();
        return Role.valueOf(authority.replace("ROLE_", ""));
    }


}
