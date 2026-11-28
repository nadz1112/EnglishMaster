package com.DACN1.EngMaster.Controller;

import com.DACN1.EngMaster.Models.Course;
import com.DACN1.EngMaster.Models.User;
import com.DACN1.EngMaster.Services.CourseServiceImp;
import com.DACN1.EngMaster.Services.UserServiceImp;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Controller
public class ManageCourseUiController {


    public final CourseServiceImp courseServiceImp;

    @Autowired
    public ManageCourseUiController(UserServiceImp userServiceImp, CourseServiceImp courseServiceImp) {

        this.courseServiceImp = courseServiceImp;
    }

    @RequestMapping(value = "/LoadCourse", method = RequestMethod.GET)
    @ResponseBody
    public ResponseEntity<Map<String, Object>> LoadCourse(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            HttpSession session) {
        User user = (User) session.getAttribute("User");
        try {
            // Load paginated courses for the user
            PageRequest pageRequest = PageRequest.of(page, size);
            Page<Course> coursePage = courseServiceImp.LoadCourse(user.getId(), pageRequest);
            System.out.println("Course page in manage: "+coursePage);
            if (coursePage.isEmpty()) {
                return ResponseEntity.noContent().build(); // Return 204 if no courses are found
            }

            // Prepare the response
            Map<String, Object> response = new HashMap<>();
            response.put("content", coursePage.getContent()); // List of courses
            response.put("currentPage", coursePage.getNumber());
            response.put("totalItems", coursePage.getTotalElements());
            response.put("totalPages", coursePage.getTotalPages());

            return ResponseEntity.ok(response); // Return 200 with paginated course data

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.noContent().build(); // 204 No Content
        }
    }


    @GetMapping("/EditCourse/{id}")
    @ResponseBody
    public ResponseEntity<Course> OpenEditCourseDetails(@PathVariable Long id, HttpSession session) {

        User user = (User) session.getAttribute("User");
        System.out.println(id);
        Course course = courseServiceImp.GetCourse(id);
        session.setAttribute("Course",course);
        return ResponseEntity.ok(course); // Return 200 with the list of courses
    }

    @GetMapping("/MainUI/EditCourse")
    public String OpenCourseDetails(HttpSession session) {
        if (session.getAttribute("Course") instanceof Course course && course.getId() != null) {
            return "redirect:/MainUI/CourseStudio/" + course.getId();
        }
        return "redirect:/MainUI/CourseStudio?tab=courses";
    }

    @DeleteMapping("/DeleteCourse/{id}")
    @ResponseBody
    public ResponseEntity<String> deleteCourse(@PathVariable Long id, HttpSession session) {
        User user = (User) session.getAttribute("User");
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("User not logged in");
        }

        boolean deleted = courseServiceImp.DeleteCourse(id, user.getId());
        if (deleted) {
            return ResponseEntity.ok("Course deleted successfully!");
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Course not found or not owned by user");
        }
    }


}
