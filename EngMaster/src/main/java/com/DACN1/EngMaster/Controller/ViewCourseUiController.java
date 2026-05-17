package com.DACN1.EngMaster.Controller;

import com.DACN1.EngMaster.Models.Course;
import com.DACN1.EngMaster.Services.CourseServiceImp;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class ViewCourseUiController {

    public final CourseServiceImp courseServiceImp;

    @Autowired
    public ViewCourseUiController( CourseServiceImp courseServiceImp) {

        this.courseServiceImp = courseServiceImp;
    }

    @RequestMapping(value = "/LoadAllCourse", method = RequestMethod.GET)
    @ResponseBody
    public ResponseEntity<Page<Course>> LoadCourse(
            @RequestParam(defaultValue = "0") int page,   // Default to page 0 if not provided
            @RequestParam(defaultValue = "10") int size,  // Default to 10 items per page if not provided
            HttpSession session) {

        Pageable pageable = PageRequest.of(page, size);  // Create Pageable object for pagination
        Page<Course> coursePage = courseServiceImp.LoadAllCourse(pageable);  // Call service with pagination

        if (coursePage.isEmpty()) {
            return ResponseEntity.noContent().build();  // Return 204 if no courses are found
        }

        return ResponseEntity.ok(coursePage);  // Return 200 with the paginated courses
    }

}
