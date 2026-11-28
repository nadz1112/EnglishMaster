package com.DACN1.EngMaster.Controller;

import com.DACN1.EngMaster.Models.Course;
import com.DACN1.EngMaster.Models.User;
import com.DACN1.EngMaster.Services.CourseServiceImp;
import com.DACN1.EngMaster.Services.CoursePreviewService;
import com.DACN1.EngMaster.Services.ExploreCourseService;
import com.DACN1.EngMaster.Services.ProgressServiceImp;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.ui.Model;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Map;

@Controller
public class ViewCourseDetailsUiController {
    public final CourseServiceImp courseServiceImp;
    public final ProgressServiceImp progressServiceImp;
    private final CoursePreviewService previews;
    private final ExploreCourseService explore;
    private final ObjectMapper json;

    @Autowired
    public ViewCourseDetailsUiController(CourseServiceImp courseServiceImp, ProgressServiceImp progressServiceImp,
                                         CoursePreviewService previews, ExploreCourseService explore, ObjectMapper json) {

        this.courseServiceImp=courseServiceImp;
        this.progressServiceImp =  progressServiceImp;
        this.previews = previews;
        this.explore = explore;
        this.json = json;

    }

    @GetMapping("/MainUI/ViewCourseDetails")
    public String preview(@RequestParam(required = false) Long courseId, HttpSession session,
                          HttpServletResponse response, Model model) {
        if (!(session.getAttribute("User") instanceof User user) || user.getId() == null) {
            return "redirect:/User/LogIn";
        }
        if (courseId == null) return "redirect:/MainUI/ViewCourse";
        response.setHeader("Cache-Control", "no-store");
        var preview = previews.load(courseId);
        if (preview == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        model.addAttribute("user", user);
        model.addAttribute("preview", preview);
        model.addAttribute("course", preview.course());
        model.addAttribute("saved", explore.isSaved(user.getId(), courseId));
        model.addAttribute("enrolled", progressServiceImp.isEnrolled(courseId, user.getId()));
        return "MainUI/ViewCourseDetails";
    }

    @PostMapping("/MainUI/ViewCourseDetails/enroll")
    public String enrollFromPreview(@RequestParam Long courseId, HttpSession session, RedirectAttributes redirect) {
        if (!(session.getAttribute("User") instanceof User user) || user.getId() == null) {
            return "redirect:/User/LogIn";
        }
        redirect.addAttribute("courseId", courseId);
        if (progressServiceImp.AddProgress(courseId, user.getId())) {
            return "redirect:/MainUI/ViewEnrolledCourseDetails";
        }
        redirect.addFlashAttribute("previewError", "Chưa đăng ký được khóa học. Hãy thử lại.");
        return "redirect:/MainUI/ViewCourseDetails";
    }

    @PostMapping("/MainUI/ViewCourseDetails/save")
    public String saveFromPreview(@RequestParam Long courseId, @RequestParam boolean save,
                                   HttpSession session, RedirectAttributes redirect) {
        if (!(session.getAttribute("User") instanceof User user) || user.getId() == null) {
            return "redirect:/User/LogIn";
        }
        if (!explore.setSaved(user.getId(), courseId, save)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        redirect.addAttribute("courseId", courseId);
        return "redirect:/MainUI/ViewCourseDetails";
    }

    @GetMapping("/LoadSelectedCourse/{courseId}")
    @ResponseBody
    public ResponseEntity<JsonNode> ViewCourseDetails(@PathVariable Long courseId, HttpSession session) {

        Course course = courseServiceImp.GetCourse(courseId);
        if (course == null) {
            return ResponseEntity.notFound().build();
        }
        User user = (User) session.getAttribute("User");
        session.setAttribute("Course",course);
        boolean enrolled = user != null && user.getId() != null && progressServiceImp.isEnrolled(courseId, user.getId());
        ObjectNode payload = json.valueToTree(course);
        payload.put("status", enrolled);
        return ResponseEntity.ok().header("X-Course-Enrolled", Boolean.toString(enrolled))
                .cacheControl(org.springframework.http.CacheControl.noStore()).body(payload);
    }

    @RequestMapping(value = "/EnrollInCourse/{CourseId}", method = RequestMethod.POST)
    @ResponseBody
    public Map<String, String> EnrollInCourse(@PathVariable Long CourseId, HttpSession httpSession) {

        User user = (User) httpSession.getAttribute("User");
        boolean enrolled = user != null && user.getId() != null && progressServiceImp.AddProgress(CourseId, user.getId());
        return Map.of("Response", enrolled ? "True" : "False");
    }

}
