package com.DA.EngMaster.Services;

import com.DA.EngMaster.Repository.UserRepository;
import com.DA.EngMaster.Models.User;
import com.DA.EngMaster.Repository.MongoCascadeDelete;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.Optional;  // Import Optional class


@Service
public class UserServiceImp implements UserService{


    private final MongoCascadeDelete cascadeDelete;
    private final UserRepository repo;

    @Autowired
    public UserServiceImp(UserRepository repo, MongoCascadeDelete cascadeDelete) {
        this.cascadeDelete = cascadeDelete;
        this.repo = repo;
    }
    @Override
    public boolean SaveUser(User user) {
        try {
            if (user.getRole() == null) user.setRole("learner");
            if (user.getId() == null) {
                String userName = user.getUserName() == null ? null : user.getUserName().strip();
                String email = user.getEmail() == null ? null : user.getEmail().strip();
                if (userName == null || userName.isBlank()
                        || user.getPassWord() == null || user.getPassWord().isBlank()) {
                    return false;
                }
                if (repo.existsByUserNameIgnoreCase(userName)) {
                    return false;
                }
                if (email != null && !email.isBlank() && repo.existsByEmailIgnoreCase(email)) {
                    return false;
                }
                user.setUserName(userName);
                user.setEmail(email);
                user.setJoinedAt(new java.util.Date());
                user.setPassWord(UserPasswords.encode(user.getPassWord()));
            }
            repo.save(user);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public User LogInUser(User credentials) {
        if (credentials.getUserName() == null) return null;
        return repo.findAllByUserName(credentials.getUserName()).stream()
                .filter(user -> UserPasswords.matches(credentials.getPassWord(), user.getPassWord()))
                .findFirst().orElse(null);
    }

    @Override
    public ArrayList<User> ViewUsers(User user) {
        ArrayList<User> users = new ArrayList<>(repo.findAll());

        Iterator<User> iterator = users.iterator();
        while (iterator.hasNext()) {
            User userfound = iterator.next();
            if (userfound.getId().equals(user.getId())) {
                iterator.remove(); // Safe removal
            }
        }

        return users;
    }


    @Override
    public Boolean DelUser(Long userId) {
        try {
            Optional<User> user = repo.findById(userId);
            if (user.isPresent()) {
                cascadeDelete.user(userId);
                return true;
            }
            return false;
        }catch (Exception e)
        {
            e.printStackTrace();
            return false;
        }
    }


}
