package com.DACS4.EngMaster.Services;


import com.DACS4.EngMaster.Models.Course;
import com.DACS4.EngMaster.Models.Session;

public interface SessionService {


    Boolean SaveSession(Session session, Course course);
    Session EditSession(Session updatedsession, Long NeedToUpdateSessionId);
     Session FindSession(Long id);
    Boolean DelSession(Long id);

}
