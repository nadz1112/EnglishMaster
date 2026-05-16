package com.DACS4.EngMaster.Controller;

import com.DACS4.EngMaster.Models.Course;
import com.DACS4.EngMaster.Models.User;
import com.DACS4.EngMaster.Services.CourseServiceImp;
import com.DACS4.EngMaster.Services.ProgressServiceImp;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Controller
public class ViewCourseDetailsUiController {
    public final CourseServiceImp courseServiceImp;
    public final ProgressServiceImp progressServiceImp;
    private final Map<String, String> response = new HashMap<>();

    @Autowired
    public ViewCourseDetailsUiController(CourseServiceImp courseServiceImp, ProgressServiceImp progressServiceImp) {

        this.courseServiceImp=courseServiceImp;
        this.progressServiceImp =  progressServiceImp;

    }

    @GetMapping("/LoadSelectedCourse/{courseId}")
    @ResponseBody
    public ResponseEntity<Course> ViewCourseDetails(@PathVariable Long courseId, HttpSession session) {

        System.out.println(courseId);
        Course course = courseServiceImp.GetCourse(courseId);
        session.setAttribute("Course",course);
        return ResponseEntity.ok(course); // Return 200 with the list of courses
    }

    @RequestMapping(value = "/EnrollInCourse/{CourseId}", method = RequestMethod.POST)
    @ResponseBody
    public Map<String, String> EnrollInCourse(@PathVariable Long CourseId, HttpSession httpSession) {

        User user = (User) httpSession.getAttribute("User");
        System.out.println("CourseId to enroll from EnrollInCourse: " + CourseId);
        System.out.println("User to enroll from EnrollInCourse: " + user);

        if(progressServiceImp.AddProgress(CourseId,user.getId()) && courseServiceImp.UpdateCourse(CourseId))
        {
            response.put("Response","True");
        }
        else {
            response.put("Response","False");
        }
        return response;
    }

}
