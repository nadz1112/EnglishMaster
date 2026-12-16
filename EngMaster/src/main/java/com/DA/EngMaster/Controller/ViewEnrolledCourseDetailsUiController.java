package com.DA.EngMaster.Controller;

import com.DA.EngMaster.Models.Course;
import com.DA.EngMaster.Models.Progress;
import com.DA.EngMaster.Models.Quizz;
import com.DA.EngMaster.Models.Session;
import com.DA.EngMaster.Models.Test;
import com.DA.EngMaster.Models.User;
import com.DA.EngMaster.Services.CoursePreviewService;
import com.DA.EngMaster.Services.CourseServiceImp;
import com.DA.EngMaster.Services.LessonAccess;
import com.DA.EngMaster.Services.ProgressServiceImp;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

import static org.springframework.data.mongodb.core.query.Criteria.where;
@Controller
public class ViewEnrolledCourseDetailsUiController {

    public final CourseServiceImp courseServiceImp;
    public final ProgressServiceImp progressServiceImp;
    private final MongoTemplate mongo;
    private final LessonAccess lessonAccess;
    private final CoursePreviewService previews;


    @Autowired
    public ViewEnrolledCourseDetailsUiController(CourseServiceImp courseServiceImp, ProgressServiceImp progressServiceImp,
                                                  MongoTemplate mongo, LessonAccess lessonAccess,
                                                  CoursePreviewService previews) {
        this.courseServiceImp = courseServiceImp;
        this.progressServiceImp = progressServiceImp;
        this.mongo = mongo;
        this.lessonAccess = lessonAccess;
        this.previews = previews;
    }

    @GetMapping("/MainUI/ViewEnrolledCourseDetails")
    public String learningPage(@RequestParam(required = false) Long courseId, HttpSession session, Model model,
                               HttpServletResponse response, RedirectAttributes redirect) {
        if (!(session.getAttribute("User") instanceof User user) || user.getId() == null) {
            return "redirect:/User/LogIn";
        }
        if (!"learner".equalsIgnoreCase(user.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (courseId == null) return "redirect:/MainUI/ViewEnrolledCourse";
        response.setHeader("Cache-Control", "no-store");
        Progress progress;
        try {
            progress = progressServiceImp.getProgress(user.getId(), courseId);
        } catch (NoSuchElementException missingEnrollment) {
            redirect.addAttribute("courseId", courseId);
            return "redirect:/MainUI/ViewCourseDetails";
        }
        var preview = previews.load(courseId);
        if (preview == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        model.addAttribute("user", user);
        model.addAttribute("course", preview.course());
        model.addAttribute("preview", preview);
        model.addAttribute("plan", previews.learningPlan(preview, progress));
        return "MainUI/ViewEnrolledCourseDetails";
    }

    @GetMapping("/LoadEnrolledCourseData/{courseId}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> ViewEnrolledCourseDetails(@PathVariable Long courseId, HttpSession session) {
        if (!(session.getAttribute("User") instanceof User user) || user.getId() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        if (!"learner".equalsIgnoreCase(user.getRole())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        try {
            Progress progress = progressServiceImp.getProgress(user.getId(), courseId);
            Course course = courseServiceImp.GetCourse(courseId);
            if (course == null) {
                return ResponseEntity.notFound().build();
            }
            session.setAttribute("Course", course);
            return ResponseEntity.ok().cacheControl(org.springframework.http.CacheControl.noStore())
                    .body(Map.of("progress", progress, "course", course));
        } catch (java.util.NoSuchElementException missingEnrollment) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/MainUI/ViewSessionDetail")
    public String openViewSessionDetails(@RequestParam(required = false) Long courseId,
                                         @RequestParam(required = false) Long lessonId,
                                         @RequestParam(required = false) String skill,
                                         Model model, HttpSession session, HttpServletResponse response) {
        if (!(session.getAttribute("User") instanceof User user) || user.getId() == null) {
            return "redirect:/User/LogIn";
        }
        if (!"learner".equalsIgnoreCase(user.getRole()) && !"lecturer".equalsIgnoreCase(user.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (courseId == null && lessonId == null) {
            return "redirect:/MainUI/ViewEnrolledCourse";
        }
        if (courseId == null || lessonId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        lessonAccess.requireAccess(courseId, lessonId, session);
        Session lesson = mongo.findOne(Query.query(where("_id").is(lessonId).and("courseId").is(courseId)), Session.class);
        if (lesson == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        response.setHeader("Cache-Control", "no-store");
        model.addAttribute("activeLesson", lesson);
        return renderSkill(courseId, lesson, skill, user, model);
    }

    private String renderSkill(Long courseId, Session lesson, String requestedSkill, User user, Model model) {
        var preview = previews.load(courseId);
        var unit = findUnit(preview, lesson.getId());
        var pages = unit.skillPages();
        var available = unit.availableSkills();
        var progress = mongo.findOne(Query.query(where("courseId").is(courseId).and("userId").is(user.getId())),
                Progress.class);
        boolean unitCompleted = progress != null && progress.getCompletedSessionIds() != null
                && progress.getCompletedSessionIds().contains(unit.id());
        var completedSkills = progress == null ? List.<String>of() : progress.completedSkills(unit.id());
        var done = completedSkills.isEmpty() && unitCompleted ? available
                : available.stream().filter(completedSkills::contains).toList();
        var order = CoursePreviewService.LESSON_SKILLS;
        String firstSkill = available.isEmpty() ? order.getFirst() : available.getFirst();
        String skill = requestedSkill != null && pages.containsKey(requestedSkill) ? requestedSkill
                : available.stream().filter(key -> !done.contains(key)).findFirst().orElse(firstSkill);
        boolean emptyUnitPage = available.isEmpty() && skill.equals(order.getFirst());
        boolean pageCompleted = done.contains(skill) || (emptyUnitPage && unitCompleted);
        int position = order.indexOf(skill);
        model.addAttribute("course", preview.course());
        model.addAttribute("unit", unit);
        model.addAttribute("pages", pages.values());
        model.addAttribute("page", pages.get(skill));
        model.addAttribute("available", available);
        model.addAttribute("done", done);
        model.addAttribute("unitCompleted", unitCompleted);
        model.addAttribute("percent", available.isEmpty() ? (unitCompleted ? 100 : 0)
                : Math.round(100f * done.size() / available.size()));
        model.addAttribute("pageCompleted", pageCompleted);
        model.addAttribute("canComplete", progress != null && !pageCompleted && (emptyUnitPage || available.contains(skill)));
        model.addAttribute("previous", available.stream().filter(key -> order.indexOf(key) < position).reduce((a, b) -> b).orElse(null));
        model.addAttribute("next", available.stream().filter(key -> order.indexOf(key) > position).findFirst().orElse(null));
        return "MainUI/LessonSkillDetail";
    }

    @PostMapping("/MainUI/courses/{courseId}/lessons/{lessonId}/skills/{skill}/complete")
    public String completeSkill(@PathVariable Long courseId, @PathVariable Long lessonId, @PathVariable String skill,
                                HttpSession session, RedirectAttributes redirect) {
        if (!(session.getAttribute("User") instanceof User user) || user.getId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        if (!"learner".equalsIgnoreCase(user.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        Long userId = lessonAccess.requireAccess(courseId, lessonId, session);
        var available = findUnit(previews.load(courseId), lessonId).availableSkills();
        boolean completed = available.isEmpty() && CoursePreviewService.LESSON_SKILLS.getFirst().equals(skill)
                ? progressServiceImp.updateSessionProgress(courseId, userId, lessonId)
                : available.contains(skill) && progressServiceImp.completeLessonSkill(courseId, userId, lessonId, skill, available);
        if (!completed) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        redirect.addAttribute("courseId", courseId);
        redirect.addAttribute("lessonId", lessonId);
        redirect.addAttribute("skill", skill);
        return "redirect:/MainUI/ViewSessionDetail";
    }

    private static CoursePreviewService.Unit findUnit(CoursePreviewService.Preview preview, Long lessonId) {
        if (preview == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return preview.units().stream().filter(unit -> unit.id().equals(lessonId)).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
    @PutMapping("/UpdateCourseSessionProgress/{courseId}/{sessionId}" )
    @ResponseBody
    public ResponseEntity<String> updateSessionProgress (@PathVariable Long courseId, @PathVariable Long sessionId , Model model, HttpSession session)
    {
        User user = (User) session.getAttribute("User");

       if (user == null || user.getId() == null) {
           return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
       }
       if (!"learner".equalsIgnoreCase(user.getRole())) {
           return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
       }
       if( progressServiceImp.updateSessionProgress(courseId,user.getId(),sessionId)) {

           return ResponseEntity.ok("Progress updated successfully");
       }
       else {

           Map<String, String> errorResponse = new HashMap<>();
           errorResponse.put("error", "An unexpected error occurred");

           return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse.toString());

       }
    }

    @GetMapping("/MainUI/ViewTest")
    public String openViewTestDetails(@RequestParam(required = false) Long courseId,
                                      @RequestParam(required = false) Long testId,
                                      Model model, HttpSession session, HttpServletResponse response) {
        if (!(session.getAttribute("User") instanceof User user) || user.getId() == null) {
            return "redirect:/User/LogIn";
        }
        if (!"learner".equalsIgnoreCase(user.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        response.setHeader("Cache-Control", "no-store");
        if (courseId == null && testId == null) return "MainUI/ViewTest";
        if (courseId == null || testId == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        if (!progressServiceImp.isEnrolled(courseId, user.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        var testQuery = Query.query(where("_id").is(testId).and("courseId").is(courseId));
        testQuery.fields().include("testName");
        var test = mongo.findOne(testQuery, Test.class);
        if (test == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        var questionQuery = Query.query(where("testId").is(testId)).with(Sort.by("num", "_id"));
        questionQuery.fields().include("title", "AnswerA", "AnswerB", "AnswerC", "AnswerD");
        var questions = mongo.find(questionQuery, Quizz.class).stream()
                .map(q -> new TestQuestion(q.getId(), q.getTitle(),
                        Arrays.asList(q.getAnswerA(), q.getAnswerB(), q.getAnswerC(), q.getAnswerD())))
                .toList();
        model.addAttribute("activeCourseId", courseId);
        model.addAttribute("activeTest", new LearnerTest(testId, test.getTestName(), questions));
        return "MainUI/ViewTest";
    }

    public record LearnerTest(Long id, String name, List<TestQuestion> questions) {}
    public record TestQuestion(Long id, String title, List<String> choices) {}

}
