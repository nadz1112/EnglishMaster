package com.DACN1.EngMaster.Services;

import com.DACN1.EngMaster.Models.Course;
import com.DACN1.EngMaster.Models.Test;

public interface TestService {
     boolean SaveTest(Test test, Course course) ;

    Test EditTest(Test updatedTest, Long NeedToUpdateTestId);
    Boolean DelTest(Long id);

    Test FindTest(Long id);
}
