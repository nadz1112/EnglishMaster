package com.DACN1.EngMaster.Services;

import com.DACN1.EngMaster.Models.User;

import java.util.ArrayList;

public interface UserService {
     boolean SaveUser(User user);
     User LogInUser(User user );

    ArrayList<User> ViewUsers(User user);


    Boolean DelUser(Long userId);
}
