package com.DACN1.EngMaster.Services;


import com.DACN1.EngMaster.Models.Course;
import com.DACN1.EngMaster.Models.Session;

public interface SessionService {


    Boolean SaveSession(Session session, Course course);
    Session EditSession(Session updatedsession, Long NeedToUpdateSessionId);
     Session FindSession(Long id);
    Boolean DelSession(Long id);

}
