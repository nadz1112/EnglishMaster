package com.DA.EngMaster.Repository;


import com.DA.EngMaster.Models.Session;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository

public interface SessionRepository extends MongoRepository<Session,Long> {
}
