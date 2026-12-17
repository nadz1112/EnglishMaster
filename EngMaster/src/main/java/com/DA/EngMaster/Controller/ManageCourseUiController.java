package com.DA.EngMaster.Controller;

import com.DA.EngMaster.Models.Course;
import com.DA.EngMaster.Models.User;
import com.DA.EngMaster.Services.CourseOwnershipGuard;
import com.DA.EngMaster.Services.CourseServiceImp;
import com.DA.EngMaster.Services.UserServiceImp;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.Map;

@Controller
public class ManageCourseUiController {


    public final CourseServiceImp courseServiceImp;
    private final CourseOwnershipGuard ownership;

    @Autowired
    public ManageCourseUiController(UserServiceImp userServiceImp, CourseServiceImp courseServiceImp,
                                    CourseOwnershipGuard ownership) {

        this.courseServiceImp = courseServiceImp;
        this.ownership = ownership;
    }

    @RequestMapping(value = "/LoadCourse", method = RequestMethod.GET)
    @ResponseBody
    public ResponseEntity<Map<String, Object>> LoadCourse(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            HttpSession session) {
        User user = ownership.requireLecturer(session);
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
        Course course = ownership.requireOwnedCourse(id, session);
        session.setAttribute("Course", course);
        return ResponseEntity.ok(course); // Return 200 with the owned course
    }

    @GetMapping("/MainUI/EditCourse")
    public String OpenCourseDetails(HttpSession session) {
        if (!(session.getAttribute("User") instanceof User user) || user.getId() == null) {
            return "redirect:/User/LogIn";
        }
        if (!"lecturer".equalsIgnoreCase(user.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (session.getAttribute("Course") instanceof Course course && course.getId() != null) {
            return "redirect:/MainUI/CourseStudio/" + course.getId();
        }
        return "redirect:/MainUI/CourseStudio?tab=courses";
    }

    @DeleteMapping("/DeleteCourse/{id}")
    @ResponseBody
    public ResponseEntity<String> deleteCourse(@PathVariable Long id, HttpSession session) {
        User user = ownership.requireLecturer(session);

        boolean deleted = courseServiceImp.DeleteCourse(id, user.getId());
        if (deleted) {
            return ResponseEntity.ok("Course deleted successfully!");
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Course not found or not owned by user");
        }
    }


}
