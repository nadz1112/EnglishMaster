package com.DACN1.EngMaster.Controller;

import com.DACN1.EngMaster.Models.Course;
import com.DACN1.EngMaster.Services.CourseServiceImp;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

@Controller
public class EditCourseUiController {
    public final CourseServiceImp courseServiceImp;

    @Autowired
    public EditCourseUiController(CourseServiceImp courseServiceImp) {

        this.courseServiceImp=courseServiceImp;
    }
    // Dùng put để cập nhật
    @RequestMapping(value = "/UpdateCourse" , method = RequestMethod.PUT)
    @ResponseBody
    public ResponseEntity<Course> UpdateCourse(@RequestBody Course UpdatedCourse, HttpSession session) {

        System.out.println("Updated course in EditCourseUi: "+UpdatedCourse);
        Course receivedCourse = courseServiceImp.UpdateCourse(UpdatedCourse);
        session.setAttribute("Course",receivedCourse);
        return ResponseEntity.ok(receivedCourse); // Return 200 with the updated course
    }


}
