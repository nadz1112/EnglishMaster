package com.DACN1.EngMaster.Repository;

import com.DACN1.EngMaster.Models.PersonalVocab;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PersonalVocabRepository extends JpaRepository<PersonalVocab, Long> {
    List<PersonalVocab> findByUserIdOrderByCreatedAtDesc(Long userId);

    Optional<PersonalVocab> findByUserIdAndWordIgnoreCase(Long userId, String word);

    Optional<PersonalVocab> findByIdAndUserId(Long id, Long userId);
}
