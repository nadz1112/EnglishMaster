package com.DACN1.EngMaster.Services;

import com.DACN1.EngMaster.Models.Course;
import com.DACN1.EngMaster.Models.Test;
import com.DACN1.EngMaster.Repository.TestRepository;
import com.DACN1.EngMaster.Repository.MongoCascadeDelete;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class TestServiceImp implements TestService {
    private final MongoCascadeDelete cascadeDelete;
    private final TestRepository repo;

    @Autowired
    public TestServiceImp(TestRepository repo, MongoCascadeDelete cascadeDelete) {
        this.cascadeDelete = cascadeDelete;
        this.repo = repo;
    }


    @Override
    public boolean SaveTest(Test test, Course course) {


        System.out.println("Test before saved: "+test);
        try {
            test.setCourse(course);
            repo.save(test);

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
                cascadeDelete.test(id);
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
