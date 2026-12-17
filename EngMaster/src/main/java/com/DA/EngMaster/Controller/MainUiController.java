package com.DA.EngMaster.Controller;

import com.DA.EngMaster.Models.Course;
import com.DA.EngMaster.Models.User;
import com.DA.EngMaster.Services.LearnerDashboardService;
import com.DA.EngMaster.Services.TeacherDashboardService;
import com.DA.EngMaster.Services.VietnameseDictionary;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;

@Controller
@RequestMapping("/MainUI")
public class MainUiController {

    private final TeacherDashboardService teacherDashboard;
    private final LearnerDashboardService learnerDashboard;
    private final VietnameseDictionary vietnameseDictionary;

    public MainUiController(TeacherDashboardService teacherDashboard, LearnerDashboardService learnerDashboard,
                            VietnameseDictionary vietnameseDictionary) {
        this.teacherDashboard = teacherDashboard;
        this.learnerDashboard = learnerDashboard;
        this.vietnameseDictionary = vietnameseDictionary;
    }

    @GetMapping("/FormLec")
    public String openForm(Model model, HttpSession session, HttpServletResponse response) {
        if (!(session.getAttribute("User") instanceof User user) || user.getId() == null) {
            return "redirect:/User/LogIn";
        }
        if (!"learner".equals(user.getRole())) return "redirect:/MainUI";
        response.setHeader("Cache-Control", "no-store");
        model.addAttribute("user", user);
        return "MainUI/FormLec";
    }
    @GetMapping("/MakeCourse")
    public String openMakeCourse() {
        return "redirect:/MainUI/CourseStudio";
    }

    @GetMapping("/ManageCourse")
    public String openManageCourse() {
        return "redirect:/MainUI/CourseStudio?tab=courses";
    }



    @GetMapping
    public String mainUI(Model model, HttpSession session,
                         @RequestParam(defaultValue = "all") String period) {
        User user = (User) session.getAttribute("User");
        if (user == null) {
            return "redirect:/User/LogIn";
        }
        model.addAttribute("user", user);
        if ("lecturer".equals(user.getRole())) {
            boolean thisMonth = "month".equals(period);
            model.addAttribute("thisMonth", thisMonth);
            model.addAttribute("overview", teacherDashboard.load(user.getId(), thisMonth));
            return "MainUI/TeacherDashboard";
        }
        if ("admin".equals(user.getRole())) {
            return "redirect:/MainUI/ManageAccount";
        }
        boolean learner = "learner".equals(user.getRole());
        model.addAttribute("learner", learner);
        model.addAttribute("learningOverview", learner ? learnerDashboard.load(user.getId())
                : LearnerDashboardService.Overview.empty());
        return "MainUI/MainUI";
    }


    @GetMapping("/CheckVocab")
    public String openCheckVocab() {
        return "redirect:/MainUI?lookup=vocab";
    }

    @GetMapping("/CheckVocab/translation")
    @ResponseBody
    public ResponseEntity<VietnameseDictionary.Entry> translateVocabulary(
            @RequestParam String word, HttpSession session) throws IOException {
        if (!(session.getAttribute("User") instanceof User)) {
            return ResponseEntity.status(401).build();
        }
        String term = word.strip();
        if (term.isEmpty() || term.length() > 80 || term.codePoints().anyMatch(Character::isISOControl)) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.of(vietnameseDictionary.find(term));
    }

    @GetMapping("/CheckGrammar")
    public String openCheckGrammar(Model model, HttpSession session)
    {
        if (!(session.getAttribute("User") instanceof User user) || user.getId() == null) {
            return "redirect:/User/LogIn";
        }
        model.addAttribute("User", user);
        return "MainUI/CheckGrammar";
    }
    @GetMapping("/ChatAI")
    public String openChatWithAi(Model model, HttpSession session) {
        if (!(session.getAttribute("User") instanceof User user)) {
            return "redirect:/User/LogIn";
        }
        if (!ChatAIController.canAccessChat(user)) {
            return "redirect:/MainUI";
        }
        model.addAttribute("user", user);
        return "MainUI/ChatAI";
    }

    @GetMapping("/ViewScore")
    public String OpenViewScore(Model model, HttpSession session)
    {
        if (!(session.getAttribute("User") instanceof User user) || user.getId() == null) {
            return "redirect:/User/LogIn";
        }
        if (!"learner".equalsIgnoreCase(user.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        model.addAttribute("User", user);
        return "MainUI/ViewScore";
    }

    @GetMapping("/Logout")
    public String logout(HttpSession session) {
        session.invalidate(); // Xóa session user hiện tại
        return "redirect:/HomePage"; // Quay lại trang homepage
    }



}
