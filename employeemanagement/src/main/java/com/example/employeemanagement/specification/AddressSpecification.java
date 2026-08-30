package com.example.employeemanagement.specification;

import com.example.employeemanagement.entity.Address;
import org.springframework.data.jpa.domain.Specification;

public class AddressSpecification {

    public static Specification<Address> isActive() {
        return (root, query, cb) -> cb.equal(root.get("status"), 'A');
    }

    public static Specification<Address> hasUserId(Long userId) {
        return (root, query, cb) ->
                userId == null ? null : cb.equal(root.get("userId"), userId);
    }

    public static Specification<Address> hasCity(String city) {
        return (root, query, cb) ->
                city == null ? null : cb.equal(cb.lower(root.get("city")), city.toLowerCase());
    }

    public static Specification<Address> hasState(String state) {
        return (root, query, cb) ->
                state == null ? null : cb.equal(cb.lower(root.get("state")), state.toLowerCase());
    }

    public static Specification<Address> hasCountry(String country) {
        return (root, query, cb) ->
                country == null ? null : cb.equal(root.get("country"), country);
    }

    public static Specification<Address> hasPostalCode(String postalCode) {
        return (root, query, cb) ->
                postalCode == null ? null : cb.equal(root.get("postalCode"), postalCode);
    }

    public static Specification<Address> addressLineContains(String text) {
        return (root, query, cb) ->
                (text == null || text.isBlank()) ? null :
                        cb.like(cb.lower(root.get("addressLine1")), "%" + text.toLowerCase() + "%");
    }

    public static Specification<Address> buildSpecification(AddressSearchCriteria criteria) {
        return Specification.where(AddressSpecification.isActive())
                .and(AddressSpecification.hasUserId(criteria.getUserId()))
                .and(AddressSpecification.hasCity(criteria.getCity()))
                .and(AddressSpecification.hasState(criteria.getState()))
                .and(AddressSpecification.hasCountry(criteria.getCountry()))
                .and(AddressSpecification.hasPostalCode(criteria.getPostalCode()))
                .and(AddressSpecification.addressLineContains(criteria.getAddressLineContains()));
    }
}
