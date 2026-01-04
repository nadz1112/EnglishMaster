package com.DACS4.EngMaster.Services;

import com.DACS4.EngMaster.Models.*;
import com.DACS4.EngMaster.Models.Course;
import com.DACS4.EngMaster.Models.Session;
import com.DACS4.EngMaster.Models.Test;
import com.DACS4.EngMaster.Models.User;
import com.DACS4.EngMaster.Repository.CourseRepository;
import com.DACS4.EngMaster.Repository.ProgressRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class CourseServiceImp implements CourseService{
    private final UserServiceImp userServiceImp;
    private final CourseRepository CourseRepo;
    private final ProgressRepository progressRepository;

    @Autowired
    public CourseServiceImp(UserServiceImp userServiceImp, CourseRepository courseRepo, ProgressRepository progressRepository) {
        this.userServiceImp = userServiceImp;
        CourseRepo = courseRepo;
        this.progressRepository = progressRepository;
    }

    @Override
    public Boolean SaveCourse(Course course, User user) {
        System.out.println("Course before saved: "+course);
        System.out.println("User before saved: "+user);


        try {

            CourseRepo.save(course);
            userServiceImp.UpdateCourseUser( user.getId(), course);
            System.out.println("Saved course: " + course);

            return true;
        }
        catch (Exception e)
        {
            System.out.println("Error Saving course");
            e.printStackTrace();
            return false;
        }
    }
    @Override
    public Boolean UpdateSessionCourse(Long CourseId, Session session)
    {
        Optional<Course> existingCourse = CourseRepo.findById(CourseId);
        try
        {
        if(existingCourse.isPresent())
        {
            Course course = existingCourse.get();
            List<Session> SessionList = new ArrayList<>();
            SessionList.add(session);
            course.setSession(SessionList);
            CourseRepo.save(course);
            System.out.println("Course updated in CourseSessionServiceImp: " + course);
            return true;
        }else {
            // User not found
            System.out.println("Course not found with ID: " + CourseId);
            return false;
        }
    } catch (Exception e) {
        e.printStackTrace();
        return false;
    }

    }

    @Override
    public Boolean UpdateTestCourse(Long CourseId, Test test)
    {
        Optional<Course> existingCourse = CourseRepo.findById(CourseId);
        try
        {
            if(existingCourse.isPresent())
            {
                Course course = existingCourse.get();
                List<Test> Testlist = new ArrayList<>();
                Testlist.add(test);
                course.setTests(Testlist);
                CourseRepo.save(course);
                System.out.println("Course updated in CourseTestServiceImp: " + course);
                return true;
            }else {
                // User not found
                System.out.println("Course not found with ID: " + CourseId);
                return false;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }

    }

    //Lấy danh sách Course của một user (CreatorId) với phân trang.
    @Override
    public Page<Course> LoadCourse(Long CreatorId,PageRequest pageRequest) {
        //List<Course> courseList = new ArrayList<>();
        System.out.println(CourseRepo.findByCreatorId(CreatorId,pageRequest));
        return CourseRepo.findByCreatorId(CreatorId, pageRequest);

    }

    @Override
    public Course GetCourse(Long CourseId) {
        try
        {
            Optional<Course> FoundCourse = CourseRepo.findById(CourseId);
            return FoundCourse.orElse(null);
        }
        catch (Exception e)
        {
            e.printStackTrace();
            return null;
        }
    }

    @Override
    public Course UpdateCourse(Course updatedCourse) {
        try
        {
            System.out.println("Course passed in: "+updatedCourse);
            Optional<Course> NeedToUpdateCourse = CourseRepo.findById(updatedCourse.getId());
            if(NeedToUpdateCourse.isPresent())
            {

                Course needToUpdateCourse = NeedToUpdateCourse.get();
                System.out.println("Course found: "+needToUpdateCourse);

                needToUpdateCourse.setCourseName(updatedCourse.getCourseName());
                needToUpdateCourse.setLevel(updatedCourse.getLevel());
                needToUpdateCourse.setDifficulty(updatedCourse.getDifficulty());
                CourseRepo.save(needToUpdateCourse);
                return needToUpdateCourse;
            }
            else return null;

        }
        catch (Exception e)
        {
            e.printStackTrace();
            return null;
        }
    }

    @Override
    public Page<Course> LoadAllCourse(Pageable pageable) {
        return CourseRepo.findAll(pageable);  // Use the repository to fetch courses with pagination
    }
    @Override
    public Page<Course> LoadEnrolledCourse(Long userId, PageRequest pageRequest) {
        try {
            return progressRepository.findCoursesByUserId(userId, pageRequest);
        } catch (Exception e) {
            e.printStackTrace();
            return Page.empty(); // Return an empty page if an error occurs
        }
    }

    @Override
    public Boolean UpdateCourse(Long courseId) {
        try{
            Optional<Course> founCourse = CourseRepo.findById(courseId);
            if (founCourse.isPresent()) {
                Course course = founCourse.get();
                course.setStatus(true);
                CourseRepo.save(course);
                return true;
            }
            else {
                return false;
            }
        }
        catch (Exception e)
        {
            e.printStackTrace();
            return false;
        }
    }

    public boolean DeleteCourse(Long courseId, Long userId) {
        Optional<Course> courseOpt = CourseRepo.findById(courseId);
        if (courseOpt.isPresent()) {
            Course course = courseOpt.get();
            // chỉ cho phép xóa nếu thuộc về user hiện tại
            if (course.getCreator() != null && course.getCreator().getId().equals(userId)) {
                CourseRepo.delete(course);
                return true;
            }
        }
        return false;
    }

}
