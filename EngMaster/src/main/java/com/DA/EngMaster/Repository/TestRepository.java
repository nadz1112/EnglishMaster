package com.DA.EngMaster.Repository;

import com.DA.EngMaster.Models.Test;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TestRepository  extends MongoRepository<Test,Long> {
}
