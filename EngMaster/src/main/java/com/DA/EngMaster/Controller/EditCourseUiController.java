package com.DA.EngMaster.Controller;

import com.DA.EngMaster.Models.Course;
import com.DA.EngMaster.Services.CourseOwnershipGuard;
import com.DA.EngMaster.Services.CourseServiceImp;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class EditCourseUiController {
    public final CourseServiceImp courseServiceImp;
    private final CourseOwnershipGuard ownership;

    @Autowired
    public EditCourseUiController(CourseServiceImp courseServiceImp, CourseOwnershipGuard ownership) {

        this.courseServiceImp=courseServiceImp;
        this.ownership = ownership;
    }
    // Dùng put để cập nhật
    @RequestMapping(value = "/UpdateCourse" , method = RequestMethod.PUT)
    @ResponseBody
    public ResponseEntity<Course> UpdateCourse(@RequestBody(required = false) Course UpdatedCourse, HttpSession session) {
        if (UpdatedCourse == null || UpdatedCourse.getId() == null) {
            ownership.requireLecturer(session);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thiếu thông tin khóa học.");
        }
        ownership.requireOwnedCourse(UpdatedCourse.getId(), session);
        if (UpdatedCourse.getCourseName() == null || UpdatedCourse.getCourseName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tên khóa học không được để trống.");
        }

        Course receivedCourse = courseServiceImp.UpdateCourse(UpdatedCourse);
        session.setAttribute("Course",receivedCourse);
        return ResponseEntity.ok(receivedCourse); // Return 200 with the updated course
    }


}
