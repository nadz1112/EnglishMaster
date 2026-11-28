package com.DACN1.EngMaster.Repository;

import com.DACN1.EngMaster.Models.Course;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;
import java.util.Collection;

@Repository

public interface CourseRepository extends MongoRepository<Course,Long> {
    Page<Course> findByCreatorId(Long userId, Pageable pageRequest); // Custom query method to find courses by User ID
    Page<Course> findByIdIn(Collection<Long> ids, Pageable pageable);

}
