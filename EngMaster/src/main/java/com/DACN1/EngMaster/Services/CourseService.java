package com.DACS4.EngMaster.Services;

import com.DACS4.EngMaster.Models.Course;
import com.DACS4.EngMaster.Models.Session;
import com.DACS4.EngMaster.Models.Test;
import com.DACS4.EngMaster.Models.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

public interface CourseService {
    Boolean SaveCourse(Course course, User user);

    Boolean UpdateSessionCourse(Long CourseId, Session session);

    Boolean UpdateTestCourse(Long CourseId, Test test);

    Page<Course> LoadCourse(Long CreatorId, PageRequest pageRequest);

    Course GetCourse(Long CourseId);

    Course UpdateCourse(Course updatedCourse);

    Page<Course> LoadAllCourse(Pageable pageable);

    Boolean UpdateCourse(Long courseId);

    Page<Course> LoadEnrolledCourse(Long id, PageRequest pageRequest);
}


