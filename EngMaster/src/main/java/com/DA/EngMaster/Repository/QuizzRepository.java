package com.DA.EngMaster.Repository;


import com.DA.EngMaster.Models.Quizz;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface QuizzRepository extends MongoRepository<Quizz,Long> {
}
