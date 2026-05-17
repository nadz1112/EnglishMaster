package com.DACN1.EngMaster.Controller;

import com.DACN1.EngMaster.Models.Course;
import com.DACN1.EngMaster.Models.Progress;
import com.DACN1.EngMaster.Models.User;
import com.DACN1.EngMaster.Services.CourseServiceImp;
import com.DACN1.EngMaster.Services.ProgressServiceImp;
import com.DACN1.EngMaster.Services.UserServiceImp;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
@Controller
public class ViewEnrolledCourseDetailsUiController {

    public final CourseServiceImp courseServiceImp;
    public final ProgressServiceImp progressServiceImp;
    public final UserServiceImp userServiceImp;
    private final Map<String, String> response = new HashMap<>();


    @Autowired
    public ViewEnrolledCourseDetailsUiController(CourseServiceImp courseServiceImp, ProgressServiceImp progressServiceImp, UserServiceImp userServiceImp) {
        this.courseServiceImp = courseServiceImp;
        this.progressServiceImp = progressServiceImp;
        this.userServiceImp = userServiceImp;
    }

    @GetMapping("/LoadEnrolledCourseData/{courseId}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> ViewEnrolledCourseDetails(@PathVariable Long courseId, HttpSession session) {
        try {
            System.out.println(courseId);
            User user = (User) session.getAttribute("User");
            Course courseData = courseServiceImp.GetCourse(courseId);
            System.out.println("User in LoadEnrolledCourseData: " + user);
            System.out.println("Course in LoadEnrolledCourseData: " + courseData);

            session.setAttribute("Course", courseData);

            if (user.getId() == null || courseId == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "Missing userId or courseId"));
            }

            // Mocked service or database calls (replace with actual logic)
            Progress progressData = progressServiceImp.getProgress(user.getId(), courseId); // Replace with actual database call

            if (progressData == null || courseData == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "Data not found"));
            }

            // Create a response with both objects
            Map<String, Object> response = new HashMap<>();
            response.put("progress", progressData);
            response.put("course", courseData);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Server error"));
        }
    }



    @GetMapping("/MainUI/ViewSessionDetail")
    public String openViewSessionDetails(Model model, HttpSession session)
    {
        User user = (User) session.getAttribute("User");
        model.addAttribute("User",user);

        session.setAttribute("User",user);

        System.out.println("User in main ui /ManageCourse "+ user);

        return"/MainUI/ViewSessionDetail" ;
    }
    @PutMapping("/UpdateCourseSessionProgress/{courseId}/{sessionId}" )
    @ResponseBody
    public ResponseEntity<String> updateSessionProgress (@PathVariable Long courseId, @PathVariable Long sessionId , Model model, HttpSession session)
    {
        User user = (User) session.getAttribute("User");

       if( progressServiceImp.updateSessionProgress(courseId,user.getId(),sessionId)) {

           return ResponseEntity.ok("Progress updated successfully");
       }
       else {

           Map<String, String> errorResponse = new HashMap<>();
           errorResponse.put("error", "An unexpected error occurred");

           return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse.toString());

       }
    }

    @PutMapping("/UpdateCourseTestProgress/{courseId}/{testId}/{correctCount}" )
    @ResponseBody
    public ResponseEntity<String> updateTestProgress (@PathVariable Long courseId, @PathVariable Long testId, @PathVariable Long correctCount , Model model, HttpSession session)
    {
        User user = (User) session.getAttribute("User");
        System.out.println("Test progress in UpdateCourseTestProgress: "+courseId+testId+correctCount);
        if(progressServiceImp.updateTestProgress(courseId,user.getId(), testId,correctCount) ) {

            return ResponseEntity.ok("Progress updated successfully");
        }
        else {

            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "An unexpected error occurred");

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse.toString());

        }
    }

    @GetMapping("/MainUI/ViewTest")
    public String openViewTestDetails(Model model, HttpSession session)
    {
        User user = (User) session.getAttribute("User");
        model.addAttribute("User",user);

        session.setAttribute("User",user);

        System.out.println("User in main ui /ManageCourse "+ user);

        return"/MainUI/ViewTest" ;
    }

    @GetMapping("/MainUI/FlashCard")
    public String openFlashCard(Model model, HttpSession session)
    {
        User user = (User) session.getAttribute("User");
        model.addAttribute("User",user);

        session.setAttribute("User",user);

        return"/MainUI/FlashCard" ;
    }

}
