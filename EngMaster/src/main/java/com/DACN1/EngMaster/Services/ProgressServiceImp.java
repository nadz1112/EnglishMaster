package com.DACN1.EngMaster.Services;

import com.DACN1.EngMaster.Models.*;
import com.DACN1.EngMaster.Repository.*;
import com.DACN1.EngMaster.Models.*;
import com.DACN1.EngMaster.Repository.*;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

@Service
public class ProgressServiceImp implements ProgressService {
    private final ProgressRepository progressRepository;
    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final SessionRepository sessionRepository;
    private final TestRepository testRepository;

    @Autowired
    public ProgressServiceImp(ProgressRepository progressRepository, UserRepository userRepository, CourseRepository courseRepository, SessionRepository sessionRepository, TestRepository testRepository) {
        this.progressRepository = progressRepository;
        this.userRepository = userRepository;
        this.courseRepository = courseRepository;
        this.sessionRepository = sessionRepository;
        this.testRepository = testRepository;
    }

    @Override
    public Boolean AddProgress(Long courseId, Long userId) {
        LocalDate today = LocalDate.now();

        java.sql.Date sqlDate = java.sql.Date.valueOf(today);

        Course course = new Course();
        User user = new User();
        Progress progress = new Progress();

        try
        {
            Optional<User> needToFindUser =  userRepository.findById(userId);
            Optional<Course> needToFindCourse =  courseRepository.findById(courseId);
            if (needToFindUser.isPresent())
            {
                user = needToFindUser.get();
            }
            if (needToFindCourse.isPresent())
            {
                course = needToFindCourse.get();
            }



            progress.setDateStarted(sqlDate);
            progress.setLastAccessed(sqlDate);
            progress.setCourse(course);
            progress.setUser(user);

            progressRepository.save(progress);

            System.out.println("Progress saved: "+progress);


            return true;

        }
        catch (Exception e)
        {
            e.printStackTrace();
            return false;
        }



    }

    @Override
    public Progress getProgress(Long userId, Long courseId) {
        Progress progress = progressRepository.findByUserIdAndCourseId(userId, courseId).get();

        LocalDateTime now = LocalDateTime.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        String formattedDateTime = now.format(formatter);
        progress.setLastAccessed(Date.valueOf(formattedDateTime));
        progressRepository.save(progress);
        return progressRepository.findByUserIdAndCourseId(userId, courseId)

                .orElseThrow(() -> new EntityNotFoundException("Progress not found for user ID: " + userId + " and course ID: " + courseId));
    }
    public Boolean updateSessionProgress(Long courseId, Long userId, Long sessionId)
    {
    try {
        Optional<Progress> foundProgress = progressRepository.findByUserIdAndCourseId(userId, courseId);
        if (foundProgress.isPresent()) {
            Progress progress = foundProgress.get();

            CurrentSessionDetails currentSessionDetails = new CurrentSessionDetails();
            Optional<Session> foundSession = sessionRepository.findById(sessionId);
            if (foundSession.isPresent()) {
                Session session = foundSession.get();
                currentSessionDetails.setSessionId(session.getId());
                currentSessionDetails.setSessionName(session.getSessionName());
                currentSessionDetails.setOrdinalNumber(session.getOrdinalNumbers());
            }

            List<Long> CompletedSessionIds = progress.getCompletedSessionIds();
            CompletedSessionIds.add(sessionId);

            progress.setCompletedSessionIds(CompletedSessionIds);
            progress.setCurrentSession(currentSessionDetails);

            progressRepository.save(progress);

        }

       

        return true;
    }
    catch (Exception e) {
        e.printStackTrace();

        return false;
    }



    }
    public Boolean updateTestProgress(Long courseId, Long userId,Long testId, Long score)
    {
        try {
         //   Optional<Progress> foundProgress = progressRepository.findByUserIdAndCourseId(courseId, userId);
            Optional<Progress> foundProgress = progressRepository.findByUserIdAndCourseId(userId, courseId);
            if (foundProgress.isPresent()) {
                Progress progress = foundProgress.get();
                CurrentTestDetails currentTestDetails = new CurrentTestDetails();
                Optional<Test> foundTest = testRepository.findById(testId);
                if (foundTest.isPresent()) {
                    Test test = foundTest.get();

                    currentTestDetails.setTestTitle(test.getTestName());
                    currentTestDetails.setTestId(test.getId());
                    currentTestDetails.setCurrentScore(Math.toIntExact(score));

                }
                List<Long> CompletedTestIds = progress.getCompletedTestIds();
                CompletedTestIds.add(testId);

                progress.setCompletedTestIds(CompletedTestIds);
                progress.setCurrentTest(currentTestDetails);

                progressRepository.save(progress);

            }
        }
        catch (Exception e)
        {
            e.printStackTrace();
            return false;
        }


                return true;
    }

}
