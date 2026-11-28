package com.DACN1.EngMaster.Controller;

import com.DACN1.EngMaster.Models.Course;
import com.DACN1.EngMaster.Models.Test;
import com.DACN1.EngMaster.Services.TestServiceImp;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.HashMap;
import java.util.Map;

@Controller
public class AddTestUiController {
    private final TestServiceImp testServiceImp;
    private final Map<String,String> response = new HashMap<>();

    @Autowired
    public AddTestUiController(TestServiceImp testServiceImp)
    {
        this.testServiceImp = testServiceImp;


    }

    @RequestMapping(value = "/AddTest", method = RequestMethod.POST)
    @ResponseBody
    public Map<String, String> SaveTest(@RequestBody Test test, HttpSession httpsession) {

        Course course = (Course) httpsession.getAttribute("Course");

        test.setCourse(course);

        if(testServiceImp.SaveTest(test,course) )
        {
            httpsession.setAttribute("Test",test);

            response.put("redirectUrl", "/AddTestDetails");

            response.put("Test_id",test.getId().toString());
            response.put("Test_name",test.getTestName());
            response.put("Test_num", test.getTestNumber().toString());

        }
        return response;
    }

    @RequestMapping("/MainUI/AddTestDetails")
    public String addTestDetails(HttpSession httpSession) {
        if (httpSession.getAttribute("Course") instanceof Course course && course.getId() != null
                && httpSession.getAttribute("Test") instanceof Test test && test.getId() != null) {
            return "redirect:/MainUI/CourseStudio/" + course.getId() + "?tab=questions&testId=" + test.getId();
        }
        return "redirect:/MainUI/CourseStudio?tab=courses";
    }

}
