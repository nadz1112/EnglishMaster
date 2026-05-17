package com.DACN1.EngMaster.Controller;

import com.DACN1.EngMaster.Models.Course;
import com.DACN1.EngMaster.Models.User;
import com.DACN1.EngMaster.Services.CourseServiceImp;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.sql.Date;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.io.IOException;

@Controller
public class AddCourseUiController {


    public final CourseServiceImp courseServiceImp;

    @Autowired
    public AddCourseUiController(CourseServiceImp courseServiceImp) {

        this.courseServiceImp=courseServiceImp;
    }


// Dug Post để tạo mới
    @RequestMapping(value = "/MakeCourse", method = RequestMethod.POST)
    @ResponseBody
    public Map<String, String> SaveCourse(
            //nhận dữ liệu từ input form.
            @RequestParam("courseName") String courseName,
            @RequestParam("difficulty") String difficulty,
            @RequestParam("level") String level,
            @RequestParam("description") String description,
            //nhận file upload từ form, có thể null.
            @RequestParam(value = "courseImage", required = false) MultipartFile courseImage,
            //lấy thông tin người dùng đang login.
            HttpSession session,
            Model model) {

        User user = (User) session.getAttribute("User");
        System.out.println("Got to Make Course UI with user:" + user);

        Map<String, String> response = new HashMap<>();

        // Check if user is logged in
        if (user == null) {
            System.out.println("User is null");
            response.put("redirectUrl", "/User/LogIn");
            return response;
        }

        // Create and populate Course object
        Course course = new Course();
        course.setCourseName(courseName);
        course.setDifficulty(difficulty);
        course.setLevel(level);
        course.setDescription(description);
        course.setAuthor(user.getUserName());
        course.setCreator(user);

        LocalDateTime now = LocalDateTime.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        String formattedDateTime = now.format(formatter);
        course.setDateCreated(Date.valueOf(formattedDateTime));

        // Handle file upload if a file is provided
        if (courseImage != null && !courseImage.isEmpty()) {
            try {
                byte[] imageBytes = courseImage.getBytes(); // Get binary data of the image
                course.setImageAvatar(imageBytes); // Set binary data to the entity
            } catch (IOException e) {
                e.printStackTrace();
                response.put("error", "File upload failed: " + e.getMessage());
                return response;
            }
        } else {
            System.out.println("No file uploaded.");
        }

        System.out.println("After modifying course: " + course);

        try {
            // Save course
            if (courseServiceImp.SaveCourse(course, user)) {
                System.out.println("Course saved successfully: " + course);

                response.put("redirectUrl", "/MakeCourse");
                model.addAttribute("CreatedCourse", course);
                session.setAttribute("Course", course);
            } else {
                System.out.println("Something went wrong while saving the course.");
                response.put("error", "Failed to save the course.");
            }
        } catch (Exception e) {
            e.printStackTrace();
            response.put("error", "An error occurred: " + e.getMessage());
        }

        return response;
    }

}
