package com.DACS4.EngMaster.Services;

import com.DACS4.EngMaster.Models.Course;
import com.DACS4.EngMaster.Models.Test;

public interface TestService {
     boolean SaveTest(Test test, Course course) ;

    Test EditTest(Test updatedTest, Long NeedToUpdateTestId);
    Boolean DelTest(Long id);

    Test FindTest(Long id);
}
