package com.example.employeemanagement.service;

import com.example.employeemanagement.dto.department.DepartmentRequestDto;
import com.example.employeemanagement.dto.department.DepartmentResponseDto;
import com.example.employeemanagement.entity.Department;
import com.example.employeemanagement.exceptions.EntityAlreadyExistsException;
import com.example.employeemanagement.exceptions.EntityNotFoundException;
import com.example.employeemanagement.mapper.DepartmentMapper;
import com.example.employeemanagement.repository.DepartmentRepository;
import com.example.employeemanagement.specification.DepartmentSearchCriteria;
import com.example.employeemanagement.specification.DepartmentSpecification;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final DepartmentMapper departmentMapper;

    @Cacheable(cacheNames = "departmentByCode", key = "#deptCode + ':' + #countryCode")
    public Department getDepartmentOrThrow(String deptCode, String countryCode) {
        return departmentRepository.findActiveByDeptCodeAndCountryCode(deptCode, countryCode)
                .orElseThrow(() -> new EntityNotFoundException("Department", "deptCode/countryCode", deptCode + "/" + countryCode));
    }

    public DepartmentResponseDto getDepartment(String deptCode, String countryCode) {
        Department entity = getDepartmentOrThrow(deptCode, countryCode);
        long count = departmentRepository.countActiveEmployees(deptCode, countryCode);
        return departmentMapper.toResponseDto(entity, count);
    }


    @Transactional
    public DepartmentResponseDto createDepartment(DepartmentRequestDto dto) {
        // Pre-check for duplicate department before persisting
        if (departmentRepository.existsByDeptCodeAndCountryCode(dto.getDeptCode(), dto.getCountryCode())) {
            throw new EntityAlreadyExistsException("Department", "deptCode/countryCode", dto.getDeptCode() + "/" + dto.getCountryCode());
        }
        try {
            Department saved = departmentRepository.save(departmentMapper.toEntity(dto));
            return departmentMapper.toResponseDto(saved, 0L);
        } catch (DataIntegrityViolationException e) {
            log.error("department insert failed for deptCode={}, countryCode={}, cause={}",
                    dto.getDeptCode(), dto.getCountryCode(), e.getMostSpecificCause().getMessage());
            throw new EntityAlreadyExistsException("Department", "deptCode/countryCode", dto.getDeptCode() + "/" + dto.getCountryCode());
        }
    }

    @Transactional
    @CacheEvict(cacheNames = "departmentByCode", key = "#deptCode + ':' + #countryCode")
    public DepartmentResponseDto updateDepartment(String deptCode, String countryCode, DepartmentRequestDto dto) {
        Department existing = departmentRepository.findActiveByDeptCodeAndCountryCode(deptCode, countryCode)
                .orElseThrow(() -> new EntityNotFoundException("Department", "deptCode/countryCode", deptCode + "/" + countryCode));
        existing.setDepartmentName(dto.getDepartmentName());
        Department saved = departmentRepository.save(existing);
        long count = departmentRepository.countActiveEmployees(deptCode, countryCode);
        return departmentMapper.toResponseDto(saved, count);
    }

    @Transactional
    @CacheEvict(cacheNames = "departmentByCode", key = "#deptCode + ':' + #countryCode")
    public void deleteDepartment(String deptCode, String countryCode) {
        if (!departmentRepository.existsByDeptCodeAndCountryCode(deptCode, countryCode)) {
            throw new EntityNotFoundException("Department", "deptCode/countryCode", deptCode + "/" + countryCode);
        }
        departmentRepository.softDelete(deptCode, countryCode);
    }


    public List<DepartmentResponseDto> searchDepartments(DepartmentSearchCriteria criteria) {
        Specification<Department> spec = DepartmentSpecification.buildSpecification(criteria);
        return departmentRepository.findAll(spec).stream()
                .map(d -> departmentMapper.toResponseDto(d,
                        departmentRepository.countActiveEmployees(d.getDeptCode(), d.getCountryCode())))
                .toList();
    }
}
