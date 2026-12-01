package com.DA.EngMaster.Repository;

import com.DA.EngMaster.Models.Grammar;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface GrammarRepository extends MongoRepository<Grammar,Long> {
}
