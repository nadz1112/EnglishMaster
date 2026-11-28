package com.DACN1.EngMaster.Repository;


import com.DACN1.EngMaster.Models.Session;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository

public interface SessionRepository extends MongoRepository<Session,Long> {
}
