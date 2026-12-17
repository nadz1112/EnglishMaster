package com.DA.EngMaster.Controller;

import com.DA.EngMaster.Models.BecomeLecRequest;
import com.DA.EngMaster.Models.User;
import com.DA.EngMaster.Services.RequestService;
import jakarta.servlet.http.HttpSession;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;

@RestController
public class LecturerApplicationController {
    private static final long MAX_CV_BYTES = 10 * 1024 * 1024;
    private static final Set<String> DEGREES = Set.of("bachelor", "master", "doctorate");
    private final RequestService requests;
    private final MessageSource messages;

    public LecturerApplicationController(RequestService requests, MessageSource messages) {
        this.requests = requests;
        this.messages = messages;
    }

    @PostMapping("/BecomeLec")
    public ResponseEntity<String> applyLecturer(HttpSession session,
            @RequestParam String fullName, @RequestParam String email, @RequestParam String phone,
            @RequestParam String degree, @RequestParam int experience, @RequestParam MultipartFile cv,
            @RequestParam String specialization, @RequestParam(defaultValue = "") String certifications,
            @RequestParam String coverLetter, @RequestParam(defaultValue = "false") boolean confirmed) {
        User user = requireRole(session, "learner");
        if (!hasText(fullName, 120) || !hasText(email, 254) || !email.strip().matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")
                || !hasText(phone, 30) || !DEGREES.contains(degree) || experience < 0 || experience > 80
                || !hasText(specialization, 240) || certifications.length() > 240 || !hasText(coverLetter, 2000)) {
            return ResponseEntity.badRequest().body(message("ui.application.invalid"));
        }
        if (!confirmed) {
            return ResponseEntity.badRequest().body(message("ui.application.confirm"));
        }
        if (!isPdf(cv)) {
            return ResponseEntity.badRequest().body(message("ui.application.pdf"));
        }
        var request = new BecomeLecRequest();
        request.setFullName(fullName.strip());
        request.setEmail(email.strip());
        request.setPhone(phone.strip());
        request.setDegree(degree);
        request.setExperience(experience);
        request.setSpecialization(specialization.strip());
        request.setCertifications(certifications.strip());
        request.setCoverLetter(coverLetter.strip());
        if (requests.saveRequest(request, cv, user.getId())) {
            return ResponseEntity.ok(message("ui.application.submitted"));
        }
        return ResponseEntity.internalServerError().body(message("ui.application.error"));
    }

    private String message(String key) {
        return messages.getMessage(key, null, LocaleContextHolder.getLocale());
    }

    @GetMapping("/GetRequest")
    public ResponseEntity<List<BecomeLecRequest>> getAllApplications(HttpSession session) {
        requireRole(session, "admin");
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(requests.getRequest());
    }

    @PostMapping("/AcceptRequest/{applicationId}")
    public ResponseEntity<String> acceptRequest(@PathVariable Long applicationId, HttpSession session) {
        User admin = requireRole(session, "admin");
        return requests.acceptApplication(applicationId, admin.getId())
                ? ResponseEntity.ok("Application accepted successfully.")
                : ResponseEntity.status(HttpStatus.NOT_FOUND).body("Application not found.");
    }

    @DeleteMapping("/DeleteRequest/{applicationId}")
    public ResponseEntity<String> deleteRequest(@PathVariable Long applicationId, HttpSession session) {
        requireRole(session, "admin");
        return requests.deleteApplication(applicationId)
                ? ResponseEntity.ok("Application deleted successfully.")
                : ResponseEntity.status(HttpStatus.NOT_FOUND).body("Application not found.");
    }

    private static boolean hasText(String value, int limit) {
        return !value.isBlank() && value.length() <= limit;
    }

    private static boolean isPdf(MultipartFile cv) {
        if (cv.isEmpty() || cv.getSize() > MAX_CV_BYTES) return false;
        try (var file = cv.getInputStream()) {
            return "%PDF-".equals(new String(file.readNBytes(5), StandardCharsets.US_ASCII));
        } catch (IOException failure) {
            return false;
        }
    }

    private static User requireRole(HttpSession session, String role) {
        if (!(session.getAttribute("User") instanceof User user) || user.getId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        if (!role.equals(user.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return user;
    }
}
