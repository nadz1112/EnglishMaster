package com.DACN1.EngMaster.Repository;

import com.DACN1.EngMaster.Models.BecomeLecRequest;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RequestRepository extends MongoRepository<BecomeLecRequest,Long> {
}
