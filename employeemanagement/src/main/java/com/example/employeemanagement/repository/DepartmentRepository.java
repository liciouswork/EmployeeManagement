package com.example.employeemanagement.repository;

import com.example.employeemanagement.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DepartmentRepository extends JpaRepository<Department, Long>, JpaSpecificationExecutor<Department> {

    @Query("SELECT d FROM Department d WHERE d.deptCode = :deptCode AND d.countryCode = :countryCode AND d.status = 'A'")
    Optional<Department> findActiveByDeptCodeAndCountryCode(@Param("deptCode") String deptCode,
                                                            @Param("countryCode") String countryCode);

    boolean existsByDeptCodeAndCountryCode(String deptCode, String countryCode);

    @Query("SELECT d FROM Department d WHERE d.countryCode = :countryCode AND d.status = 'A'")
    List<Department> findActiveByCountryCode(@Param("countryCode") String countryCode);

    @Query("SELECT COUNT(e) FROM Employee e WHERE e.deptCode = :deptCode AND e.userCountry = :countryCode AND e.status = 'A'")
    long countActiveEmployees(@Param("deptCode") String deptCode, @Param("countryCode") String countryCode);

    @Modifying
    @Query("UPDATE Department d SET d.status = 'I' WHERE d.deptCode = :deptCode AND d.countryCode = :countryCode")
    void softDelete(@Param("deptCode") String deptCode, @Param("countryCode") String countryCode);
}