package com.DACN1.EngMaster.Services;

import com.DACN1.EngMaster.Models.Course;
import com.DACN1.EngMaster.Models.Progress;
import com.DACN1.EngMaster.Models.User;
import com.DACN1.EngMaster.Repository.CourseRepository;
import com.DACN1.EngMaster.Repository.MongoCascadeDelete;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.util.Optional;

import static org.springframework.data.mongodb.core.query.Criteria.where;

@Service
public class CourseServiceImp implements CourseService{
    private final MongoCascadeDelete cascadeDelete;
    private final CourseRepository CourseRepo;
    private final MongoTemplate mongo;

    @Autowired
    public CourseServiceImp(CourseRepository courseRepo, MongoTemplate mongo, MongoCascadeDelete cascadeDelete) {
        this.cascadeDelete = cascadeDelete;
        CourseRepo = courseRepo;
        this.mongo = mongo;
    }

    @Override
    public Boolean SaveCourse(Course course, User user) {
        System.out.println("Course before saved: "+course);
        System.out.println("User before saved: "+user);


        try {

            course.setCreator(user);
            CourseRepo.save(course);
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
        Query enrollmentQuery = Query.query(where("userId").is(userId).and("courseId").ne(null));
        var courseIds = mongo.findDistinct(enrollmentQuery, "courseId", Progress.class, Long.class);
        return courseIds.isEmpty() ? Page.empty(pageRequest)
                : CourseRepo.findByIdIn(courseIds, pageRequest.withSort(Sort.by("_id")));
    }

    public boolean DeleteCourse(Long courseId, Long userId) {
        Optional<Course> courseOpt = CourseRepo.findById(courseId);
        if (courseOpt.isPresent()) {
            Course course = courseOpt.get();
            // chỉ cho phép xóa nếu thuộc về user hiện tại
            if (course.getCreator() != null && course.getCreator().getId().equals(userId)) {
                cascadeDelete.course(courseId);
                return true;
            }
        }
        return false;
    }

}
