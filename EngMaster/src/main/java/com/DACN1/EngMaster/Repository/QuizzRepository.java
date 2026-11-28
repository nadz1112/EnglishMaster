package com.DACN1.EngMaster.Repository;


import com.DACN1.EngMaster.Models.Quizz;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface QuizzRepository extends MongoRepository<Quizz,Long> {
}
