package com.DA.EngMaster.Services;

import com.DA.EngMaster.Models.Course;
import com.DA.EngMaster.Models.Test;

public interface TestService {
     boolean SaveTest(Test test, Course course) ;

    Test EditTest(Test updatedTest, Long NeedToUpdateTestId);
    Boolean DelTest(Long id);

    Test FindTest(Long id);
}
