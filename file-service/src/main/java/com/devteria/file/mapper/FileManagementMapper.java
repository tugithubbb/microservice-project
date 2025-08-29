package com.devteria.file.mapper;

import com.devteria.file.dto.response.FileInfo;
import com.devteria.file.entity.Filemanagenment;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface FileManagementMapper {
    @Mapping(target = "id",source = "name")
    Filemanagenment toFileManagement(FileInfo fileInfo);
}
