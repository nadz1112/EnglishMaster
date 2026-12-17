package com.DA.EngMaster.Controller;

import com.DA.EngMaster.Models.Session;
import com.DA.EngMaster.Models.User;
import com.DA.EngMaster.Models.Vocab;
import com.DA.EngMaster.Services.LessonAccess;
import jakarta.servlet.http.HttpSession;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import static org.springframework.data.mongodb.core.query.Criteria.where;

@Controller
public class FlashCardController {
    private final MongoTemplate mongo;
    private final LessonAccess access;

    public FlashCardController(MongoTemplate mongo, LessonAccess access) {
        this.mongo = mongo;
        this.access = access;
    }

    @GetMapping("/MainUI/FlashCard")
    public String open(@RequestParam(required = false) Long courseId,
                       @RequestParam(required = false) Long lessonId,
                       @RequestParam(defaultValue = "false") boolean preview,
                       Model model, HttpSession session) {
        if (!(session.getAttribute("User") instanceof User user) || user.getId() == null) {
            return "redirect:/User/LogIn";
        }
        if (!"learner".equalsIgnoreCase(user.getRole()) && !"lecturer".equalsIgnoreCase(user.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (courseId == null || lessonId == null) {
            return "redirect:/MainUI/ViewEnrolledCourse";
        }
        access.requireAccess(courseId, lessonId, session);
        Session lesson = mongo.findOne(Query.query(where("_id").is(lessonId).and("courseId").is(courseId)), Session.class);
        if (lesson == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        model.addAttribute("courseId", courseId);
        model.addAttribute("lesson", lesson);
        boolean editingPreview = preview && "lecturer".equals(user.getRole());
        model.addAttribute("preview", editingPreview);
        model.addAttribute("reviewKey", editingPreview ? "" : "course:" + user.getId() + ":" + courseId + ":" + lessonId);
        model.addAttribute("cards", mongo.find(Query.query(where("sessionId").is(lessonId)).with(Sort.by("_id")), Vocab.class));
        return "MainUI/FlashCard";
    }
}
