package com.DACN1.EngMaster.Controller;

import com.DACN1.EngMaster.Models.Session;
import com.DACN1.EngMaster.Services.SessionServiceImp;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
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
    Map<String, String> response = new HashMap<>();

    @Autowired
    public EditSessionUiController(SessionServiceImp sessionServiceImp)
    {
        this.sessionServiceImp = sessionServiceImp;
    }

    @RequestMapping(value = "/EditSession", method = RequestMethod.PUT)
    @ResponseBody
    public Map<String,String> EditSession(@RequestBody Session Updatedsession, HttpSession httpsession)
    {

        System.out.println("Updated session: "+Updatedsession);
        Session session = sessionServiceImp.EditSession(Updatedsession, Updatedsession.getId());
        if(session != null )
        {

            httpsession.setAttribute("Session",session);

            response.put("Session_id",session.getId().toString());
            response.put("Session_name",session.getSessionName());
            response.put("Session_num",session.getOrdinalNumbers().toString());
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
    public ResponseEntity<Session> OpenEditSessionDetails(@PathVariable Long id, Model model) {

        Session session = sessionServiceImp.FindSession(id);
        System.out.println("Session in Edit Session Ui Controller: " +session);
        model.addAttribute("Session",session);

        ObjectMapper mapper = new ObjectMapper();
        try {
            String json = mapper.writeValueAsString(session);
            System.out.println("Serialized JSON: " + json);
        } catch (JsonProcessingException e) {
            e.printStackTrace();
        }

        return ResponseEntity.ok(session);
    }


    @RequestMapping(value = "/Delsession/{id}", method = RequestMethod.DELETE)
    @ResponseBody
    public Map<String,String> DelSession(@PathVariable Long id, Model model) {

        if(sessionServiceImp.DelSession(id))
        {
            response.put("Response","True");
        }
        return response;
    }


    }


