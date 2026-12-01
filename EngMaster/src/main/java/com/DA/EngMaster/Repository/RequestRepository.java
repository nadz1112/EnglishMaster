package com.DA.EngMaster.Repository;

import com.DA.EngMaster.Models.BecomeLecRequest;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RequestRepository extends MongoRepository<BecomeLecRequest,Long> {
}
