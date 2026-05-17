package com.DACN1.EngMaster.Services;

import com.DACN1.EngMaster.Repository.UserRepository;
import com.DACN1.EngMaster.Models.Course;
import com.DACN1.EngMaster.Models.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.Optional;  // Import Optional class
import java.util.List;


@Service
public class UserServiceImp implements UserService{


    private final UserRepository repo;

    @Autowired
    public UserServiceImp(UserRepository repo) {
        this.repo = repo;
    }
    @Override
    public boolean SaveUser(User user) {
        try {
            if (user.getRole() == null) user.setRole("learner");
            repo.save(user);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public User LogInUser( User User) {
        System.out.println("Try to login user: "+User);
        try {
            List<User> UserList = repo.findAll();
            for (User user : UserList) {

                System.out.println("found: "+user);


                if( user.getUserName().equals(User.getUserName()) && user.getPassWord().equals(User.getPassWord()))
                {
                    System.out.println("Same");

                    return user;

                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
        System.out.println("Pass");
        return null;

    }

    @Override
    public ArrayList<User> ViewUsers(User user) {
        System.out.println("Admin user : " + user);
        ArrayList<User> users = (ArrayList<User>) repo.findAll();
        System.out.println("User List : " + users);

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
    public Boolean UpdateCourseUser(Long userId, Course course) {
        try {
            // Fetch the user by ID directly from the repository
            Optional<User> existingUser = repo.findById(userId); // userId is of type Long
            if (existingUser.isPresent()) {
                // User exists, update the course
                User user = existingUser.get();
                List<Course> CourseList = new ArrayList<>();
                CourseList.add(course);
                user.setCreatedCourses(CourseList); // Update user
                repo.save(user); // Save updated user
                System.out.println("User updated: " + user);
                return true;
            } else {
                // User not found
                System.out.println("User not found with ID: " + userId);
                return false;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public Boolean DelUser(Long userId) {
        try {
            Optional<User> user = repo.findById(userId);
            if (user.isPresent()) {
                repo.deleteById(userId);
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
