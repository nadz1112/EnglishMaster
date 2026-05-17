package com.DACN1.EngMaster.Repository;


import com.DACN1.EngMaster.Models.Course;
import com.DACN1.EngMaster.Models.Progress;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;


@Repository
public interface ProgressRepository extends JpaRepository<Progress,Long> {

    @Query("SELECT p.course FROM Progress p WHERE p.user.id = :userId")
    Page<Course> findCoursesByUserId(@Param("userId") Long userId, Pageable pageable);
    @Query("SELECT p FROM Progress p WHERE p.user.id = :userId AND p.course.id = :courseId")
    Optional<Progress> findByUserIdAndCourseId(@Param("userId") Long userId, @Param("courseId") Long courseId);

}
