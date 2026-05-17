package com.DACN1.EngMaster.Services;

import com.DACN1.EngMaster.Models.Course;
import com.DACN1.EngMaster.Models.Test;
import com.DACN1.EngMaster.Repository.TestRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class TestServiceImp implements TestService {
    private final TestRepository repo;
    private final CourseServiceImp courseServiceImp;

    @Autowired
    public TestServiceImp(TestRepository repo,CourseServiceImp courseServiceImp) {
        this.repo = repo;
        this.courseServiceImp = courseServiceImp;
    }


    @Override
    public boolean SaveTest(Test test, Course course) {


        System.out.println("Test before saved: "+test);
        try {
            repo.save(test);
            courseServiceImp.UpdateTestCourse(course.getId(),test);

            return true;
        }
        catch (Exception e)
        {
            System.out.println("Error Saving session: ");
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public Test EditTest(Test updatedTest, Long NeedToUpdateTestId) {
        try {
            Optional<Test> NeedToUpdateTest = repo.findById(NeedToUpdateTestId);
            if (NeedToUpdateTest.isPresent()) {
                Test test = NeedToUpdateTest.get();
                test.setTestName(updatedTest.getTestName());
                test.setTestNumber(updatedTest.getTestNumber());
                repo.save(test);
                return test;
            }
            else
                return null;
        }
        catch (Exception e)
        {
            e.printStackTrace();
            return null;
        }
    }

    public Boolean DelTest(Long id) {

        try
        {
            if (repo.existsById(id)) {
                repo.deleteById(id);
                return true;
            }
            else return false;
        }
        catch (Exception e)
        {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public Test FindTest(Long id) {
        try {
            Optional<Test> test = repo.findById(id);
            if (test.isPresent()) {
                System.out.println("Found test: "+test.get());
                return test.get();
            }
            else
                System.out.println("Can't find session");
            return null;
        }
        catch (Exception e)
        {
            e.printStackTrace();
            return null;
        }
    }


}
