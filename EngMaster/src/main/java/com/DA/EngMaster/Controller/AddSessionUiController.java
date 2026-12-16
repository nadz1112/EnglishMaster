package com.DA.EngMaster.Controller;

import com.DA.EngMaster.Models.Course;
import com.DA.EngMaster.Models.Session;
import com.DA.EngMaster.Models.User;
import com.DA.EngMaster.Services.CourseOwnershipGuard;
import com.DA.EngMaster.Services.SessionServiceImp;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.Map;

@Controller
public class AddSessionUiController {

    private final SessionServiceImp sessionServiceImp;
    private final CourseOwnershipGuard ownership;

    @Autowired
    public AddSessionUiController(SessionServiceImp sessionServiceImp, CourseOwnershipGuard ownership)
    {
        this.sessionServiceImp = sessionServiceImp;
        this.ownership = ownership;
    }

    @RequestMapping(value = "/AddSession", method = RequestMethod.POST)
    @ResponseBody
    public Map<String, String> SaveSession(@RequestBody Session session, HttpSession httpsession) {
        ownership.requireLecturer(httpsession);
        Course sessionCourse = (Course) httpsession.getAttribute("Course");
        if (sessionCourse == null || sessionCourse.getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Chưa chọn khóa học.");
        }
        Course course = ownership.requireOwnedCourse(sessionCourse.getId(), httpsession);

        Map<String, String> response = new HashMap<>();
        session.setCourse(course);
        session.setStatus(false);

        if(sessionServiceImp.SaveSession(session,course) )
        {

            httpsession.setAttribute("Session",session);

            response.put("redirectUrl", "/AddSessionDetails");

            response.put("Session_id",session.getId().toString());
            response.put("Session_name",session.getSessionName());
            response.put("Session_num",session.getOrdinalNumbers() != null ? session.getOrdinalNumbers().toString() : "");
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
        if (!(httpSession.getAttribute("User") instanceof User user) || user.getId() == null) {
            return "redirect:/User/LogIn";
        }
        if (!"lecturer".equalsIgnoreCase(user.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (httpSession.getAttribute("Course") instanceof Course course && course.getId() != null
                && httpSession.getAttribute("Session") instanceof Session lesson && lesson.getId() != null) {
            return "redirect:/MainUI/CourseStudio/" + course.getId() + "?tab=vocabulary&lessonId=" + lesson.getId();
        }
        return "redirect:/MainUI/CourseStudio?tab=courses";
    }

}
