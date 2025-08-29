package com.devteria.file.repository;

import com.devteria.file.dto.response.FileInfo;
import com.devteria.file.entity.Filemanagenment;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Repository;
import org.springframework.util.DigestUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Repository
@Slf4j
public class FileRepository {
    @Value("${app.file.storage-dir}")
    String storageDir;

    @Value("${app.file.download-prefix}")
    String urlPrefix;
    public FileInfo store(MultipartFile file) throws IOException {
        Path folder = Paths.get(storageDir);
        String fileExtension = StringUtils.getFilenameExtension(file.getOriginalFilename());
        log.info("File extension: {}", fileExtension);
        String fileName = Objects.isNull(fileExtension)
                ?  UUID.randomUUID().toString()
                : UUID.randomUUID() + "." + fileExtension;
        log.info("fileName: {}", fileName);
        Path filePath = folder.resolve(fileName).normalize().toAbsolutePath();
        log.info("filePath: {}", filePath);
        Files.copy(file.getInputStream(),filePath, StandardCopyOption.REPLACE_EXISTING);
        return FileInfo.builder()
                .name(fileName)
                .size(file.getSize())
                .contentType(file.getContentType())
                .md5CheckSum(DigestUtils.md5DigestAsHex(file.getInputStream()))
                .path(filePath.toString())
                .url(urlPrefix + fileName)
                .build();
    }
    public List<FileInfo> storeMutiple(MultipartFile[] files) throws IOException {
        List<FileInfo> storedFiles = new ArrayList<>();
        for(MultipartFile file : files){
            if(!file.isEmpty()){
                FileInfo fileInfo = store(file);
                storedFiles.add(fileInfo);
            }
        }
        return storedFiles;
    }
    public Resource read(Filemanagenment filemanagenment) throws IOException {
      var data = Files.readAllBytes(Path.of(filemanagenment.getPath()));
      return new ByteArrayResource(data);
    }
}
