package com.DA.EngMaster.Controller;

import com.DA.EngMaster.Models.Session;
import com.DA.EngMaster.Services.CourseOwnershipGuard;
import com.DA.EngMaster.Services.SessionServiceImp;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Controller
public class EditSessionUiController {
    private final SessionServiceImp sessionServiceImp;
    private final CourseOwnershipGuard ownership;

    @Autowired
    public EditSessionUiController(SessionServiceImp sessionServiceImp, CourseOwnershipGuard ownership)
    {
        this.sessionServiceImp = sessionServiceImp;
        this.ownership = ownership;
    }

    @RequestMapping(value = "/EditSession", method = RequestMethod.PUT)
    @ResponseBody
    public Map<String,String> EditSession(@RequestBody(required = false) Session Updatedsession, HttpSession httpsession)
    {
        ownership.requireOwnedSession(Updatedsession == null ? null : Updatedsession.getId(), httpsession);
        Map<String, String> response = new HashMap<>();
        Session session = sessionServiceImp.EditSession(Updatedsession, Updatedsession.getId());
        if(session != null )
        {

            httpsession.setAttribute("Session",session);

            response.put("Session_id",session.getId().toString());
            response.put("Session_name",session.getSessionName());
            response.put("Session_num",session.getOrdinalNumbers() != null ? session.getOrdinalNumbers().toString() : "");
            response.put("Session_description",session.getDescription());

            response.put("Response", "True");
        }
        else
        {
            response.put("Response","Error");
        }

        return response;
    }
    @RequestMapping(value = "/OpenEditSessionDetail/{id}", method = RequestMethod.GET)
    @ResponseBody
    public ResponseEntity<Session> OpenEditSessionDetails(@PathVariable Long id, Model model, HttpSession httpsession) {
        Session session = ownership.requireOwnedSession(id, httpsession);
        model.addAttribute("Session",session);
        return ResponseEntity.ok(session);
    }


    @RequestMapping(value = "/Delsession/{id}", method = RequestMethod.DELETE)
    @ResponseBody
    public Map<String,String> DelSession(@PathVariable Long id, Model model, HttpSession httpsession) {
        ownership.requireOwnedSession(id, httpsession);
        Map<String, String> response = new HashMap<>();
        if(sessionServiceImp.DelSession(id))
        {
            response.put("Response","True");
        }
        return response;
    }


    }


