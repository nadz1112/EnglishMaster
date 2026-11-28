package com.DACN1.EngMaster.Repository;

import com.DACN1.EngMaster.Models.Test;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TestRepository  extends MongoRepository<Test,Long> {
}
