package com.DA.EngMaster.Controller;

import com.DA.EngMaster.Models.Course;
import com.DA.EngMaster.Models.User;
import com.DA.EngMaster.Services.CourseServiceImp;
import com.DA.EngMaster.Services.ExploreCourseService;
import com.DA.EngMaster.Services.LearnerDashboardService;
import com.DA.EngMaster.Services.LearnerDashboardService.LibraryFilters;
import com.DA.EngMaster.Services.ProgressServiceImp;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import java.util.HashMap;
import java.util.Map;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

@Controller
public class ViewEnrolledCourseUiController {
    private final CourseServiceImp courseServiceImp;
    private final LearnerDashboardService learnerDashboard;
    private final ExploreCourseService explore;
    private final ProgressServiceImp progress;

    public ViewEnrolledCourseUiController(CourseServiceImp courseServiceImp, LearnerDashboardService learnerDashboard,
                                          ExploreCourseService explore, ProgressServiceImp progress) {
        this.courseServiceImp = courseServiceImp;
        this.learnerDashboard = learnerDashboard;
        this.explore = explore;
        this.progress = progress;
    }

    @GetMapping("/MainUI/ViewEnrolledCourse")
    public String show(@ModelAttribute("filters") LibraryFilters filters, HttpSession session,
                       HttpServletResponse response, Model model) {
        if (!(session.getAttribute("User") instanceof User user) || user.getId() == null) {
            return "redirect:/User/LogIn";
        }
        if (!"learner".equalsIgnoreCase(user.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        response.setHeader("Cache-Control", "no-store");
        model.addAttribute("user", user);
        model.addAttribute("library", learnerDashboard.library(user.getId(), filters));
        return "MainUI/ViewEnrolledCourse";
    }

    @PostMapping("/MainUI/ViewEnrolledCourse/saved")
    public String bookmark(@RequestParam Long courseId, @RequestParam boolean save,
                           @ModelAttribute("filters") LibraryFilters filters, HttpSession session,
                           RedirectAttributes redirect) {
        if (!(session.getAttribute("User") instanceof User user) || user.getId() == null) {
            return "redirect:/User/LogIn";
        }
        if (!"learner".equalsIgnoreCase(user.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (!progress.isEnrolled(courseId, user.getId()) || !explore.setSaved(user.getId(), courseId, save)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        redirect.addAttribute("q", filters.q()).addAttribute("level", filters.level())
                .addAttribute("status", filters.status()).addAttribute("sort", filters.sort())
                .addAttribute("page", filters.page());
        return "redirect:/MainUI/ViewEnrolledCourse";
    }

    @RequestMapping(value = "/LoadEnrolledCourse", method = RequestMethod.GET)
    @ResponseBody
    public ResponseEntity<Map<String, Object>> LoadEnrolledCourse(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            HttpSession session) {

        if (!(session.getAttribute("User") instanceof User user) || user.getId() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        if (!"learner".equalsIgnoreCase(user.getRole())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        // Fetch enrolled courses with pagination
        PageRequest pageRequest = PageRequest.of(Math.max(page, 0), Math.max(1, Math.min(size, 50)));
        Page<Course> coursePage = courseServiceImp.LoadEnrolledCourse(user.getId(), pageRequest);

        // Prepare the response with paginated data
        Map<String, Object> response = new HashMap<>();
        response.put("content", coursePage.getContent()); // Courses for the current page
        response.put("currentPage", coursePage.getNumber());
        response.put("totalPages", coursePage.getTotalPages());
        response.put("totalElements", coursePage.getTotalElements());

        return ResponseEntity.ok().cacheControl(org.springframework.http.CacheControl.noStore()).body(response);
    }

}
