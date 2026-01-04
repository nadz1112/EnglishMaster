package com.DACS4.EngMaster.Repository;

import com.DACS4.EngMaster.Models.Course;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository

public interface CourseRepository extends JpaRepository<Course,Long> {
    Page<Course> findByCreatorId(Long userId, PageRequest pageRequest); // Custom query method to find courses by User ID

}
