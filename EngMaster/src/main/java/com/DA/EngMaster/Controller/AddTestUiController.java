package com.DA.EngMaster.Controller;

import com.DA.EngMaster.Models.Course;
import com.DA.EngMaster.Models.Test;
import com.DA.EngMaster.Models.User;
import com.DA.EngMaster.Services.CourseOwnershipGuard;
import com.DA.EngMaster.Services.TestServiceImp;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.Map;

@Controller
public class AddTestUiController {
    private final TestServiceImp testServiceImp;
    private final CourseOwnershipGuard ownership;

    @Autowired
    public AddTestUiController(TestServiceImp testServiceImp, CourseOwnershipGuard ownership)
    {
        this.testServiceImp = testServiceImp;
        this.ownership = ownership;
    }

    @RequestMapping(value = "/AddTest", method = RequestMethod.POST)
    @ResponseBody
    public Map<String, String> SaveTest(@RequestBody Test test, HttpSession httpsession) {
        ownership.requireLecturer(httpsession);
        Course sessionCourse = (Course) httpsession.getAttribute("Course");
        if (sessionCourse == null || sessionCourse.getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Chưa chọn khóa học.");
        }
        Course course = ownership.requireOwnedCourse(sessionCourse.getId(), httpsession);

        Map<String, String> response = new HashMap<>();
        test.setCourse(course);

        if(testServiceImp.SaveTest(test,course) )
        {
            httpsession.setAttribute("Test",test);

            response.put("redirectUrl", "/AddTestDetails");

            response.put("Test_id",test.getId().toString());
            response.put("Test_name",test.getTestName());
            response.put("Test_num", test.getTestNumber() != null ? test.getTestNumber().toString() : "");

        }
        return response;
    }

    @RequestMapping("/MainUI/AddTestDetails")
    public String addTestDetails(HttpSession httpSession) {
        if (!(httpSession.getAttribute("User") instanceof User user) || user.getId() == null) {
            return "redirect:/User/LogIn";
        }
        if (!"lecturer".equalsIgnoreCase(user.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (httpSession.getAttribute("Course") instanceof Course course && course.getId() != null
                && httpSession.getAttribute("Test") instanceof Test test && test.getId() != null) {
            return "redirect:/MainUI/CourseStudio/" + course.getId() + "?tab=questions&testId=" + test.getId();
        }
        return "redirect:/MainUI/CourseStudio?tab=courses";
    }

}
