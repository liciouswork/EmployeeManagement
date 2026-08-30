package com.example.employeemanagement.repository;

import com.example.employeemanagement.entity.Address;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AddressRepository extends JpaRepository<Address, Long>, JpaSpecificationExecutor<Address> {

    @Query("SELECT a FROM Address a WHERE a.userId = :userId AND a.status = 'A'")
    Optional<Address> findActiveByUserId(@Param("userId") Long userId);

    @Query("SELECT CASE WHEN COUNT(a) > 0 THEN true ELSE false END " +
            "FROM Address a WHERE a.userId = :userId AND a.status = 'A'")
    boolean existsActiveByUserId(@Param("userId") Long userId);

    @Modifying
    @Query("UPDATE Address a SET a.status = 'I' WHERE a.userId = :userId")
    void softDeleteByUserId(@Param("userId") Long userId);
}
