package com.DACN1.EngMaster.Controller;

import com.DACN1.EngMaster.Models.Course;
import com.DACN1.EngMaster.Models.User;
import com.DACN1.EngMaster.Services.CourseServiceImp;
import com.DACN1.EngMaster.Services.ProgressServiceImp;
import com.DACN1.EngMaster.Services.UserServiceImp;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RequestParam;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

// Your project-specific imports


@Controller
public class ViewEnrolledCourseUiController {
    public final CourseServiceImp courseServiceImp;
    public final ProgressServiceImp progressServiceImp;
    public final UserServiceImp userServiceImp;
    private final Map<String, String> response = new HashMap<>();


    @Autowired
    public ViewEnrolledCourseUiController(CourseServiceImp courseServiceImp, ProgressServiceImp progressServiceImp, UserServiceImp userServiceImp) {
        this.courseServiceImp = courseServiceImp;
        this.progressServiceImp = progressServiceImp;
        this.userServiceImp = userServiceImp;
    }

    @RequestMapping(value = "/LoadEnrolledCourse", method = RequestMethod.GET)
    @ResponseBody
    public ResponseEntity<Map<String, Object>> LoadEnrolledCourse(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            HttpSession session) {

        User user = (User) session.getAttribute("User");

        System.out.println("User in load enrolled course: " + user);
        // Fetch enrolled courses with pagination
        PageRequest pageRequest = PageRequest.of(page, size);
        Page<Course> coursePage = courseServiceImp.LoadEnrolledCourse(user.getId(), pageRequest);
        System.out.println("Load all course with userid "+coursePage);
        if (coursePage.isEmpty()) {
            return ResponseEntity.noContent().build(); // Return 204 if no courses are found
        }

        // Prepare the response with paginated data
        Map<String, Object> response = new HashMap<>();
        response.put("content", coursePage.getContent()); // Courses for the current page
        response.put("currentPage", coursePage.getNumber());
        response.put("totalPages", coursePage.getTotalPages());
        response.put("totalElements", coursePage.getTotalElements());

        return ResponseEntity.ok(response); // Return 200 with the paginated data
    }



}
