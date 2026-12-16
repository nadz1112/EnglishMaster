package com.DA.EngMaster.Controller;

import com.DA.EngMaster.Models.Course;
import com.DA.EngMaster.Models.User;
import com.DA.EngMaster.Services.ExploreCourseService;
import com.DA.EngMaster.Services.ExploreCourseService.Filters;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.net.URLConnection;
import java.util.Set;

import static org.springframework.data.mongodb.core.query.Criteria.where;

@Controller
@RequestMapping("/MainUI/ViewCourse")
public class ExploreCourseController {
    private final ExploreCourseService explore;
    private final MongoTemplate mongo;

    public ExploreCourseController(ExploreCourseService explore, MongoTemplate mongo) {
        this.explore = explore;
        this.mongo = mongo;
    }

    @GetMapping
    public String show(@ModelAttribute("filters") Filters filters, HttpSession session, Model model) {
        User user = user(session);
        if (user == null) {
            return "redirect:/User/LogIn";
        }
        if (!canBrowseCourses(user)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        model.addAttribute("user", user);
        model.addAttribute("catalog", explore.load(user.getId(), filters));
        return "MainUI/ViewCourse";
    }

    @PostMapping("/saved")
    public String bookmark(@RequestParam Long courseId, @RequestParam boolean save,
                           @ModelAttribute("filters") Filters filters, HttpSession session, RedirectAttributes redirect) {
        User user = user(session);
        if (user == null) {
            return "redirect:/User/LogIn";
        }
        if (!canBrowseCourses(user)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (!explore.setSaved(user.getId(), courseId, save)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        redirect.addAttribute("q", filters.q()).addAttribute("level", filters.level())
                .addAttribute("difficulty", filters.difficulty()).addAttribute("lessons", filters.lessons())
                .addAttribute("lecturer", filters.lecturer()).addAttribute("sort", filters.sort())
                .addAttribute("saved", filters.saved()).addAttribute("page", filters.page());
        return "redirect:/MainUI/ViewCourse";
    }

    @GetMapping("/{courseId}/cover")
    @ResponseBody
    public ResponseEntity<Resource> legacyCover(@PathVariable Long courseId, HttpSession session,
                                                HttpServletRequest request) throws IOException {
        User user = user(session);
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        if (!canBrowseCourses(user)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        Query filter = Query.query(where("_id").is(courseId));
        filter.fields().include("imageAvatar", "imageAvatarGridFsId");
        Course course = mongo.findOne(filter, Course.class);
        byte[] image = course == null ? null : course.getImageAvatar();
        String mime = image == null ? null : URLConnection.guessContentTypeFromStream(new ByteArrayInputStream(image));
        if (mime == null || !Set.of("image/jpeg", "image/png", "image/gif").contains(mime)) {
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create(request.getContextPath() + "/Img/teacher-dashboard-books.webp")).build();
        }
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(mime)).cacheControl(CacheControl.noCache().cachePrivate())
                .header("X-Content-Type-Options", "nosniff").body(new ByteArrayResource(image));
    }

    private static boolean canBrowseCourses(User user) {
        return "learner".equalsIgnoreCase(user.getRole()) || "lecturer".equalsIgnoreCase(user.getRole());
    }

    private static User user(HttpSession session) {
        return session.getAttribute("User") instanceof User user && user.getId() != null ? user : null;
    }
}
