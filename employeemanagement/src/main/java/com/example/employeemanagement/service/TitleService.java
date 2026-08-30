package com.example.employeemanagement.service;

import com.example.employeemanagement.dto.title.TitleRequestDto;
import com.example.employeemanagement.dto.title.TitleResponseDto;
import com.example.employeemanagement.entity.Department;
import com.example.employeemanagement.entity.Title;
import com.example.employeemanagement.exceptions.BusinessValidationException;
import com.example.employeemanagement.exceptions.EntityAlreadyExistsException;
import com.example.employeemanagement.exceptions.EntityNotFoundException;
import com.example.employeemanagement.mapper.TitleMapper;
import com.example.employeemanagement.repository.TitleRepository;
import com.example.employeemanagement.specification.TitleSearchCriteria;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.example.employeemanagement.specification.TitleSpecification.buildSpecification;

@Service
@RequiredArgsConstructor
public class TitleService {

    private final TitleRepository titleRepository;
    private final TitleMapper titleMapper;
    private final DepartmentService departmentService;

    @Cacheable(cacheNames = "titleByKey",
            key = "#deptCode + ':' + #countryCode + ':' + #userTitle")
    public Title getTitleOrThrow(String deptCode, String countryCode, String userTitle) {
        return titleRepository.findActiveByDeptCodeAndCountryCodeAndUserTitle(deptCode, countryCode, userTitle)
                .orElseThrow(() -> new EntityNotFoundException("Title", "userTitle", userTitle));
    }

    public void validateTitleExists(String deptCode, String countryCode, String userTitle) {
        titleRepository.findActiveByDeptCodeAndCountryCodeAndUserTitle(deptCode, countryCode, userTitle)
                .orElseThrow(() -> new BusinessValidationException(
                        String.format("Job title '%s' is not valid for department '%s' in country '%s'",
                                userTitle, deptCode, countryCode)));
    }

    @Transactional
    public TitleResponseDto createTitle(TitleRequestDto dto) {
        titleRepository.findActiveByDeptCodeAndCountryCodeAndUserTitle(
                        dto.getDeptCode(), dto.getCountryCode(), dto.getUserTitle())
                .ifPresent(t -> { throw new EntityAlreadyExistsException("Title", "userTitle", dto.getUserTitle()); });

        Department dept = departmentService.getDepartmentOrThrow(dto.getDeptCode(), dto.getCountryCode());
        Title saved = titleRepository.save(titleMapper.toEntity(dto));
        TitleResponseDto response = titleMapper.toResponseDto(saved);
        response.setDepartmentName(dept.getDepartmentName());
        return response;
    }

    @Transactional
    @CacheEvict(cacheNames = "titleByKey", key = "#deptCode + ':' + #countryCode + ':' + #userTitle")
    public TitleResponseDto updateTitle(String deptCode, String countryCode, String userTitle, TitleRequestDto dto) {
        Title existing = titleRepository.findActiveByDeptCodeAndCountryCodeAndUserTitle(deptCode, countryCode, userTitle)
                .orElseThrow(() -> new EntityNotFoundException("Title", "userTitle", userTitle));

        Department dept = departmentService.getDepartmentOrThrow(dto.getDeptCode(), dto.getCountryCode());

        // Prevent collision if composite key changed
        boolean keyChanged = !dto.getDeptCode().equals(deptCode)
                || !dto.getCountryCode().equals(countryCode)
                || !dto.getUserTitle().equals(userTitle);
        if (keyChanged) {
            titleRepository.findActiveByDeptCodeAndCountryCodeAndUserTitle(
                            dto.getDeptCode(), dto.getCountryCode(), dto.getUserTitle())
                    .ifPresent(t -> { throw new EntityAlreadyExistsException("Title", "userTitle", dto.getUserTitle()); });
        }

        existing.setDeptCode(dto.getDeptCode());
        existing.setCountryCode(dto.getCountryCode());
        existing.setUserTitle(dto.getUserTitle());
        Title saved = titleRepository.save(existing);

        TitleResponseDto response = titleMapper.toResponseDto(saved);
        response.setDepartmentName(dept.getDepartmentName());
        return response;
    }

    @Transactional
    @CacheEvict(cacheNames = "titleByKey", key = "#deptCode + ':' + #countryCode + ':' + #userTitle")
    public void deleteTitle(String deptCode, String countryCode, String userTitle) {
        Title title = titleRepository.findActiveByDeptCodeAndCountryCodeAndUserTitle(deptCode, countryCode, userTitle)
                .orElseThrow(() -> new EntityNotFoundException("Title", "userTitle", userTitle));
        titleRepository.softDelete(title.getId());
    }

    public List<TitleResponseDto> searchTitles(TitleSearchCriteria criteria) {
        Specification<Title> spec = buildSpecification(criteria);
        return titleRepository.findAll(spec).stream()
                .map(t -> {
                    TitleResponseDto dto = titleMapper.toResponseDto(t);
                    dto.setDepartmentName(departmentService.getDepartmentOrThrow(t.getDeptCode(), t.getCountryCode()).getDepartmentName());
                    return dto;
                })
                .toList();
    }
}
