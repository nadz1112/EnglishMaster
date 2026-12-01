package com.DA.EngMaster.Services;


import com.DA.EngMaster.Models.Course;
import com.DA.EngMaster.Models.Session;

public interface SessionService {


    Boolean SaveSession(Session session, Course course);
    Session EditSession(Session updatedsession, Long NeedToUpdateSessionId);
     Session FindSession(Long id);
    Boolean DelSession(Long id);

}
