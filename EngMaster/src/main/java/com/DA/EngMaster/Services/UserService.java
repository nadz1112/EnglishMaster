package com.DA.EngMaster.Services;

import com.DA.EngMaster.Models.User;

import java.util.ArrayList;

public interface UserService {
     boolean SaveUser(User user);
     User LogInUser(User user );

    ArrayList<User> ViewUsers(User user);


    Boolean DelUser(Long userId);
}
