package com.DACN1.EngMaster.Controller;

import com.DACN1.EngMaster.Models.Course;
import com.DACN1.EngMaster.Models.Session;
import com.DACN1.EngMaster.Services.SessionServiceImp;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Controller
public class AddSessionUiController {

    private final SessionServiceImp sessionServiceImp;
    private final  Map<String, String> response = new HashMap<>();

    @Autowired
    public AddSessionUiController(SessionServiceImp sessionServiceImp)
    {
        this.sessionServiceImp = sessionServiceImp;
    }

    @RequestMapping(value = "/AddSession", method = RequestMethod.POST)
    @ResponseBody
    public Map<String, String> SaveSession(@RequestBody Session session, HttpSession httpsession) {
        Course course = (Course) httpsession.getAttribute("Course");

        System.out.println("Course in AddSession: "+course);

        session.setCourse(course);
        session.setStatus(false);
        System.out.println("Session in ui: "+session);

        if(sessionServiceImp.SaveSession(session,course) )
        {

            httpsession.setAttribute("Session",session);

            response.put("redirectUrl", "/AddSessionDetails");

            response.put("Session_id",session.getId().toString());
            response.put("Session_name",session.getSessionName());
            response.put("Session_num",session.getOrdinalNumbers().toString());
            response.put("Session_description",session.getDescription());

        }
        else
        {
            response.put("Response","Error");
        }

        return response;
    }

    @RequestMapping("/MainUI/AddSessionDetails")
    public String OpenAddSessionDetails(HttpSession httpSession) {
        if (httpSession.getAttribute("Course") instanceof Course course && course.getId() != null
                && httpSession.getAttribute("Session") instanceof Session lesson && lesson.getId() != null) {
            return "redirect:/MainUI/CourseStudio/" + course.getId() + "?tab=vocabulary&lessonId=" + lesson.getId();
        }
        return "redirect:/MainUI/CourseStudio?tab=courses";
    }

}
