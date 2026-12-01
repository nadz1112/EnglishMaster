package com.DA.EngMaster.Services;

import com.DA.EngMaster.Models.Course;
import com.DA.EngMaster.Models.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

public interface CourseService {
    Boolean SaveCourse(Course course, User user);

    Page<Course> LoadCourse(Long CreatorId, PageRequest pageRequest);

    Course GetCourse(Long CourseId);

    Course UpdateCourse(Course updatedCourse);

    Page<Course> LoadAllCourse(Pageable pageable);


    Page<Course> LoadEnrolledCourse(Long id, PageRequest pageRequest);
}


