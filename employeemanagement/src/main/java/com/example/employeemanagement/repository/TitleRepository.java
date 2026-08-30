package com.example.employeemanagement.repository;

import com.example.employeemanagement.entity.Title;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TitleRepository extends JpaRepository<Title, Long>, JpaSpecificationExecutor<Title> {

    @Query("SELECT t FROM Title t WHERE t.deptCode = :deptCode AND t.status = 'A'")
    List<Title> findActiveByDeptCode(@Param("deptCode") String deptCode);

    @Query("SELECT t FROM Title t WHERE t.deptCode = :deptCode AND t.countryCode = :countryCode AND t.status = 'A'")
    List<Title> findActiveByDeptCodeAndCountryCode(@Param("deptCode") String deptCode,
                                                   @Param("countryCode") String countryCode);

    @Query("SELECT t FROM Title t WHERE t.deptCode = :deptCode AND t.countryCode = :countryCode " +
            "AND t.userTitle = :userTitle AND t.status = 'A'")
    Optional<Title> findActiveByDeptCodeAndCountryCodeAndUserTitle(@Param("deptCode") String deptCode,
                                                                   @Param("countryCode") String countryCode,
                                                                   @Param("userTitle") String userTitle);

    @Modifying
    @Query("UPDATE Title t SET t.status = 'I' WHERE t.id = :id")
    void softDelete(@Param("id") Long id);
}
