package com.DACS4.EngMaster.Controller;

import com.DACS4.EngMaster.Services.UserServiceImp;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.HashMap;
import java.util.Map;

@Controller
public class DeleteUserUiController {
    public final UserServiceImp userServiceImp;
    private final Map<String, String> response = new HashMap<>();


    @Autowired
    public DeleteUserUiController(UserServiceImp userServiceImp) {

        this.userServiceImp = userServiceImp;
    }

    @RequestMapping(value = "/DeleteUser/{userId}", method = RequestMethod.DELETE)
    @ResponseBody
    public Map<String, String> DelUser(@PathVariable Long userId) {
        System.out.println("Id to delete from del quizz: " + userId);
        if(userServiceImp.DelUser(userId))
        {
            response.put("Response","True");
        }
        return response;
    }
}
