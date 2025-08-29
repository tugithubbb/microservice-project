package com.devteria.file.controller;

import com.devteria.file.dto.response.ApiResponse;
import com.devteria.file.dto.response.FileData;
import com.devteria.file.dto.response.FileInfo;
import com.devteria.file.dto.response.FileResponse;
import com.devteria.file.service.FileService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE,makeFinal = true)
public class FileController {
    FileService fileService;
    @PostMapping("/media/upload")
    ApiResponse<FileResponse> uploadMeida(@RequestParam("file") MultipartFile file) throws IOException {
        return  ApiResponse.<FileResponse>builder()
                .result(fileService.uploadFile(file))
                .build();
    }
    @PostMapping("/upload/multiple")
    ApiResponse<Object> uploadMulti( @RequestParam("files") MultipartFile[] files) throws IOException {
        return ApiResponse.builder()
                .result(fileService.uploadMulti(files))
                .build();
    }
    @GetMapping("/media/download/{fileName}")
    ResponseEntity<Resource> downloadMeida(@PathVariable String fileName) throws IOException {
        var fileData = fileService.download(fileName);
        return ResponseEntity.<Resource>ok()
                .header(HttpHeaders.CONTENT_TYPE,fileData.contentType())
                .body(fileData.resource());
    }



}
