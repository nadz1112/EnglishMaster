package com.DA.EngMaster.Repository;

import com.DA.EngMaster.Models.Progress;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface ProgressRepository extends MongoRepository<Progress, Long> {
    Page<Progress> findByUserId(Long userId, Pageable pageable);
    Optional<Progress> findByUserIdAndCourseId(Long userId, Long courseId);
}
