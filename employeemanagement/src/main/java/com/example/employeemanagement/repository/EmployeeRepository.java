package com.example.employeemanagement.repository;

import com.example.employeemanagement.entity.Employee;
import com.example.employeemanagement.enums.EmpStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long>, JpaSpecificationExecutor<Employee> {

    @Query("SELECT e FROM Employee e WHERE e.userId = :userId AND e.status = 'A'")
    Optional<Employee> findActiveByUserId(@Param("userId") Long userId);

    @Query("SELECT e FROM Employee e WHERE e.userEmail = :userEmail AND e.status = 'A'")
    Optional<Employee> findActiveByUserEmail(@Param("userEmail") String userEmail);

    @Query("SELECT e FROM Employee e WHERE e.deptCode = :deptCode AND e.status = 'A'")
    List<Employee> findActiveByDeptCode(@Param("deptCode") String deptCode);

    @Query("SELECT e FROM Employee e WHERE e.managerUserId = :managerUserId AND e.status = 'A'")
    List<Employee> findActiveByManagerUserId(@Param("managerUserId") Long managerUserId);

    @Query("SELECT e FROM Employee e WHERE e.relationshipManagerUserId = :rmUserId AND e.status = 'A'")
    List<Employee> findActiveByRelationshipManagerUserId(@Param("rmUserId") Long rmUserId);

    @Query("SELECT e FROM Employee e WHERE e.userStatus = :userStatus AND e.status = 'A'")
    List<Employee> findActiveByUserStatus(@Param("userStatus") EmpStatus userStatus);

    @Query("SELECT COUNT(e) FROM Employee e WHERE e.deptCode = :deptCode AND e.status = 'A'")
    long countActiveByDeptCode(@Param("deptCode") String deptCode);

    @Query("SELECT e FROM Employee e WHERE e.status = 'A' " +
            "AND e.userId NOT IN (SELECT a.userId FROM Address a WHERE a.status = 'A')")
    List<Employee> findActiveEmployeesWithoutActiveAddress();

    @Modifying
    @Query("UPDATE Employee e SET e.status = 'I' WHERE e.userId = :userId")
    void softDelete(@Param("userId") Long userId);
}
