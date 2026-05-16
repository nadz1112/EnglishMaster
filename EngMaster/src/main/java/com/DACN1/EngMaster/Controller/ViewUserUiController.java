package com.DACS4.EngMaster.Controller;

import com.DACS4.EngMaster.Models.User;
import com.DACS4.EngMaster.Services.UserServiceImp;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

@Controller
public class ViewUserUiController {

    public final UserServiceImp userServiceImp;
    private final Map<String, String> response = new HashMap<>();


    @Autowired
    public ViewUserUiController(UserServiceImp userServiceImp) {

        this.userServiceImp = userServiceImp;
    }

    @RequestMapping(value = "/GetAccounts", method = RequestMethod.GET)
    @ResponseBody
    public ResponseEntity<ArrayList<User>> LoadGetAccounts(HttpSession session) {

        User user = (User) session.getAttribute("User");
         System.out.println(user);
        ArrayList<User> userList = userServiceImp.ViewUsers(user);

        if (userList.isEmpty()) {
            return ResponseEntity.noContent().build(); // Return 204 if no courses are found
        }

        return ResponseEntity.ok(userList); // Return 200 with the list of courses
    }



}
