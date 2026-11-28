package com.DACN1.EngMaster.Repository;

import com.DACN1.EngMaster.Models.PersonalVocab;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PersonalVocabRepository extends MongoRepository<PersonalVocab, Long> {
    List<PersonalVocab> findByUserIdOrderByCreatedAtDesc(Long userId);

    long deleteByIdAndUserId(Long id, Long userId);
}
