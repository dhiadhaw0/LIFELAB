package com.lifelab.storage.mapper;

import com.lifelab.storage.dto.FileResponse;
import com.lifelab.storage.dto.FileUrls;
import com.lifelab.storage.entity.StoredFile;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(imports = FileUrls.class)
public interface FileMapper {

    @Mapping(target = "url", expression = "java(FileUrls.of(file.getId()))")
    FileResponse toResponse(StoredFile file);
}
