package com.DACN1.EngMaster.Controller;

import com.DACN1.EngMaster.Models.PersonalVocab;
import com.DACN1.EngMaster.Models.User;
import com.DACN1.EngMaster.Models.Vocab;
import com.DACN1.EngMaster.Services.PersonalVocabService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Controller
@RequestMapping("/MainUI")
public class PersonalVocabController {

    private final PersonalVocabService personalVocabService;

    public PersonalVocabController(PersonalVocabService personalVocabService) {
        this.personalVocabService = personalVocabService;
    }

    private boolean isLearner(User user) {
        return user != null && user.getId() != null && "learner".equalsIgnoreCase(user.getRole());
    }

    @GetMapping("/Notebook")
    public String notebookPage(HttpSession session, Model model) {
        User user = (User) session.getAttribute("User");
        if (user == null) {
            return "redirect:/User/LogIn";
        }
        if (!isLearner(user)) {
            return "redirect:/MainUI";
        }
        model.addAttribute("user", user);
        return "MainUI/Notebook";
    }

    @GetMapping("/Notebook/Flashcards")
    public String flashcards(@RequestParam(defaultValue = "all") String topic,
                             @RequestParam(defaultValue = "") String q,
                             @RequestParam(defaultValue = "all") String status,
                             HttpSession session, Model model) {
        User user = (User) session.getAttribute("User");
        if (user == null) return "redirect:/User/LogIn";
        if (!isLearner(user)) return "redirect:/MainUI";
        var cards = personalVocabService.getNotebook(user.getId(), topic, q, status).stream().map(word -> {
            var card = new Vocab();
            card.setVocabulary(word.getWord());
            card.setMeaning(word.getMeaningVi());
            card.setPhonetic(word.getIpa());
            card.setFlashcardExample(word.getExampleEn());
            return card;
        }).toList();
        model.addAttribute("cards", cards);
        return "MainUI/NotebookFlashcards";
    }

    @GetMapping("/api/notebook")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> listNotebook(
            @RequestParam(required = false, defaultValue = "all") String topic,
            @RequestParam(required = false, defaultValue = "") String q,
            @RequestParam(required = false, defaultValue = "all") String status,
            HttpSession session) {

        User user = (User) session.getAttribute("User");
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("success", false, "error", "Chưa đăng nhập"));
        }
        if (!isLearner(user)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("success", false, "error", "Chức năng chỉ dành cho Học viên"));
        }

        List<PersonalVocab> all = personalVocabService.getNotebook(user.getId(), "all", "", "all");
        List<PersonalVocab> filtered = personalVocabService.getNotebook(user.getId(), topic, q, status);
        long masteredCount = all.stream().filter(PersonalVocab::isMastered).count();

        return ResponseEntity.ok(Map.of(
                "success", true,
                "total", all.size(),
                "masteredCount", masteredCount,
                "learningCount", all.size() - masteredCount,
                "items", filtered
        ));
    }

    @PostMapping("/api/notebook")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> saveToNotebook(
            @RequestBody Map<String, Object> body,
            HttpSession session) {

        User user = (User) session.getAttribute("User");
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("success", false, "error", "Chưa đăng nhập"));
        }
        if (!isLearner(user)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("success", false, "error", "Chức năng chỉ dành cho Học viên"));
        }

        try {
            if (body.get("items") instanceof List<?> rawList) {
                var result = personalVocabService.saveBatch(user, rawList);
                return ResponseEntity.ok(Map.of(
                        "success", result.failedCount() == 0,
                        "savedCount", result.saved().size(),
                        "failedCount", result.failedCount(),
                        "items", result.saved()
                ));
            }
            PersonalVocab saved = personalVocabService.saveOrUpdateWord(user, body);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "item", saved
            ));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("success", false, "error", "Lỗi lưu sổ tay: " + e.getMessage()));
        }
    }

    @PatchMapping("/api/notebook/{id}/toggle")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> toggleMastered(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, Object> body,
            HttpSession session) {

        User user = (User) session.getAttribute("User");
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("success", false, "error", "Chưa đăng nhập"));
        }
        if (!isLearner(user)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("success", false, "error", "Chức năng chỉ dành cho Học viên"));
        }

        Object desired = body == null ? null : body.get("mastered");
        if (body != null && !(desired instanceof Boolean)) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "error", "Trạng thái từ vựng không hợp lệ"));
        }
        Optional<PersonalVocab> updated = personalVocabService.updateMastered(id, user.getId(), (Boolean) desired);
        if (updated.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("success", false, "error", "Không tìm thấy từ vựng trong sổ tay"));
        }
        return ResponseEntity.ok(Map.of("success", true, "item", updated.get()));
    }

    @DeleteMapping("/api/notebook/{id}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> deleteWord(
            @PathVariable Long id,
            HttpSession session) {

        User user = (User) session.getAttribute("User");
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("success", false, "error", "Chưa đăng nhập"));
        }
        if (!isLearner(user)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("success", false, "error", "Chức năng chỉ dành cho Học viên"));
        }

        boolean deleted = personalVocabService.deleteWord(id, user.getId());
        if (!deleted) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("success", false, "error", "Không tìm thấy từ vựng trong sổ tay"));
        }
        return ResponseEntity.ok(Map.of("success", true));
    }
}
