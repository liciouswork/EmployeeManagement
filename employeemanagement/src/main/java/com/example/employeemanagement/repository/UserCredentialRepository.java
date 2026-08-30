package com.example.employeemanagement.repository;

import com.example.employeemanagement.entity.UserCredential;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserCredentialRepository extends JpaRepository<UserCredential, Long> {

    @Query("SELECT u FROM UserCredential u WHERE u.username = :username AND u.status = 'A'")
    Optional<UserCredential> findActiveByUsername(@Param("username") String username);

    @Query("SELECT u FROM UserCredential u WHERE u.employeeUserId = :employeeUserId AND u.status = 'A'")
    Optional<UserCredential> findActiveByEmployeeUserId(@Param("employeeUserId") Long employeeUserId);

    @Modifying
    @Query("UPDATE UserCredential u SET u.status = 'I' WHERE u.employeeUserId = :employeeUserId")
    void softDeleteByEmployeeUserId(@Param("employeeUserId") Long employeeUserId);
}
