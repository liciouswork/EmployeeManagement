package com.example.employeemanagement.specification;

import com.example.employeemanagement.entity.Employee;
import com.example.employeemanagement.enums.EmpStatus;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;

public class EmployeeSpecification {

    public static Specification<Employee> isActive() {
        return (root, query, cb) -> cb.equal(root.get("status"), 'A');
    }

    public static Specification<Employee> hasDeptCode(String deptCode) {
        return (root, query, cb) ->
                deptCode == null ? null : cb.equal(root.get("deptCode"), deptCode);
    }

    public static Specification<Employee> hasUserStatus(EmpStatus userStatus) {
        return (root, query, cb) ->
                userStatus == null ? null : cb.equal(root.get("userStatus"), userStatus);
    }

    public static Specification<Employee> hasManagerUserId(Long managerUserId) {
        return (root, query, cb) ->
                managerUserId == null ? null : cb.equal(root.get("managerUserId"), managerUserId);
    }

    public static Specification<Employee> hasUserCountry(String userCountry) {
        return (root, query, cb) ->
                userCountry == null ? null : cb.equal(root.get("userCountry"), userCountry);
    }

    public static Specification<Employee> nameContains(String name) {
        return (root, query, cb) -> {
            if (name == null || name.isBlank()) return null;
            String pattern = "%" + name.toLowerCase() + "%";
            return cb.or(
                    cb.like(cb.lower(root.get("firstName")), pattern),
                    cb.like(cb.lower(root.get("lastName")), pattern)
            );
        };
    }

    public static Specification<Employee> hiredBetween(LocalDate from, LocalDate to) {
        return (root, query, cb) -> {
            if (from != null && to != null) return cb.between(root.get("hireDate"), from, to);
            if (from != null) return cb.greaterThanOrEqualTo(root.get("hireDate"), from);
            if (to != null) return cb.lessThanOrEqualTo(root.get("hireDate"), to);
            return null;
        };
    }

    public static Specification<Employee> buildSpecification(EmployeeSearchCriteria criteria) {
        return Specification.where(EmployeeSpecification.isActive())
                .and(EmployeeSpecification.hasDeptCode(criteria.getDeptCode()))
                .and(EmployeeSpecification.hasUserStatus(criteria.getUserStatus()))
                .and(EmployeeSpecification.hasManagerUserId(criteria.getManagerUserId()))
                .and(EmployeeSpecification.hasUserCountry(criteria.getUserCountry()))
                .and(EmployeeSpecification.nameContains(criteria.getName()))
                .and(EmployeeSpecification.hiredBetween(criteria.getHiredFrom(), criteria.getHiredTo()));
    }
}
