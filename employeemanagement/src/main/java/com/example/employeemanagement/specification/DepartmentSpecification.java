package com.example.employeemanagement.specification;

import com.example.employeemanagement.entity.Department;
import org.springframework.data.jpa.domain.Specification;

public class DepartmentSpecification {

    public static Specification<Department> isActive() {
        return (root, query, cb) -> cb.equal(root.get("status"), 'A');
    }

    public static Specification<Department> hasDeptCode(String deptCode) {
        return (root, query, cb) ->
                deptCode == null ? null : cb.equal(root.get("deptCode"), deptCode);
    }

    public static Specification<Department> hasCountryCode(String countryCode) {
        return (root, query, cb) ->
                countryCode == null ? null : cb.equal(root.get("countryCode"), countryCode);
    }

    public static Specification<Department> nameContains(String name) {
        return (root, query, cb) ->
                (name == null || name.isBlank()) ? null :
                        cb.like(cb.lower(root.get("departmentName")), "%" + name.toLowerCase() + "%");
    }

    public static Specification<Department> buildSpecification(DepartmentSearchCriteria criteria) {
        return Specification.where(DepartmentSpecification.isActive())
                .and(DepartmentSpecification.hasDeptCode(criteria.getDeptCode()))
                .and(DepartmentSpecification.hasCountryCode(criteria.getCountryCode()))
                .and(DepartmentSpecification.nameContains(criteria.getName()));
    }
}
