package com.DACN1.EngMaster.Repository;

import com.DACN1.EngMaster.Models.Vocab;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface VocabRepository extends MongoRepository<Vocab,Long>
        {
}
