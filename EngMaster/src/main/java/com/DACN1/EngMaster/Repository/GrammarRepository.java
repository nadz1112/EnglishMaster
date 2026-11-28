package com.DACN1.EngMaster.Repository;

import com.DACN1.EngMaster.Models.Grammar;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface GrammarRepository extends MongoRepository<Grammar,Long> {
}
