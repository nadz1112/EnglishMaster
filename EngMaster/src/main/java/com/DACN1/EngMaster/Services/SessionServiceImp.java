package com.DACN1.EngMaster.Services;

import com.DACN1.EngMaster.Models.Course;
import com.DACN1.EngMaster.Models.Session;
import com.DACN1.EngMaster.Repository.SessionRepository;
import com.DACN1.EngMaster.Repository.MongoCascadeDelete;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class SessionServiceImp implements SessionService {
    private final MongoCascadeDelete cascadeDelete;
    private final SessionRepository repo;

    @Autowired
    public SessionServiceImp(SessionRepository repo, MongoCascadeDelete cascadeDelete) {
        this.cascadeDelete = cascadeDelete;
        this.repo = repo;
    }



    @Override
    public Boolean SaveSession(Session session, Course course) {
        System.out.println("Course before saved: "+course);
        System.out.println("Session before saved: "+session);
        try {
            session.setCourse(course);
            repo.save(session);
            System.out.println("Saved session: " + session);
            System.out.println("Updated course: " + course);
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
    public Session EditSession(Session updatedsession, Long NeedToUpdateSessionId) {
        try {
            Optional<Session> NeedToUpdateSession = repo.findById(NeedToUpdateSessionId);
            if (NeedToUpdateSession.isPresent()) {
                Session session = NeedToUpdateSession.get();
                session.setSessionName(updatedsession.getSessionName());
                session.setOrdinalNumbers(updatedsession.getOrdinalNumbers());
                repo.save(session);
                return session;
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
    @Override
    public Session FindSession(Long id)
    {
        try {
            Optional<Session> session = repo.findById(id);
            if (session.isPresent()) {
                System.out.println("Found session: "+session.get());
                return session.get();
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

    @Override
    public Boolean DelSession(Long id) {
        try
        {
            if (repo.existsById(id)) {
                cascadeDelete.session(id);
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
}

