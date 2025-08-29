package com.devteria.file.repository;

import com.devteria.file.entity.Filemanagenment;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface FileManagementRepository extends MongoRepository<Filemanagenment,String> {

}
