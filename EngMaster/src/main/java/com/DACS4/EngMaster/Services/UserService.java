package com.DACS4.EngMaster.Services;

import com.DACS4.EngMaster.Models.Course;
import com.DACS4.EngMaster.Models.User;

import java.util.ArrayList;

public interface UserService {
     boolean SaveUser(User user);
     User LogInUser(User user );

    ArrayList<User> ViewUsers(User user);

    Boolean UpdateCourseUser(Long userId, Course course);


    Boolean DelUser(Long userId);
}
