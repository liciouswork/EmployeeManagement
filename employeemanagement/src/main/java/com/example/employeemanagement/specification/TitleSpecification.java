package com.example.employeemanagement.specification;

import com.example.employeemanagement.entity.Title;
import org.springframework.data.jpa.domain.Specification;

public class TitleSpecification {

    public static Specification<Title> isActive() {
        return (root, query, cb) -> cb.equal(root.get("status"), 'A');
    }

    public static Specification<Title> hasDeptCode(String deptCode) {
        return (root, query, cb) ->
                deptCode == null ? null : cb.equal(root.get("deptCode"), deptCode);
    }

    public static Specification<Title> hasCountryCode(String countryCode) {
        return (root, query, cb) ->
                countryCode == null ? null : cb.equal(root.get("countryCode"), countryCode);
    }

    public static Specification<Title> titleContains(String text) {
        return (root, query, cb) ->
                (text == null || text.isBlank()) ? null :
                        cb.like(cb.lower(root.get("userTitle")), "%" + text.toLowerCase() + "%");
    }

    public static Specification<Title> buildSpecification(TitleSearchCriteria criteria) {
        return Specification.where(TitleSpecification.isActive())
                .and(TitleSpecification.hasDeptCode(criteria.getDeptCode()))
                .and(TitleSpecification.hasCountryCode(criteria.getCountryCode()))
                .and(TitleSpecification.titleContains(criteria.getTitleContains()));
    }
}
