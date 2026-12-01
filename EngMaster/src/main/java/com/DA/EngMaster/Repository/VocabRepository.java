package com.DA.EngMaster.Repository;

import com.DA.EngMaster.Models.Vocab;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface VocabRepository extends MongoRepository<Vocab,Long>
        {
}
