package com.example.employeemanagement.mapper;

import com.example.employeemanagement.dto.title.TitleRequestDto;
import com.example.employeemanagement.dto.title.TitleResponseDto;
import com.example.employeemanagement.entity.Title;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface TitleMapper {

    Title toEntity(TitleRequestDto dto);

    @Mapping(target = "departmentName", ignore = true)
    TitleResponseDto toResponseDto(Title entity);
}
