package com.DACN1.EngMaster.Controller;

import com.DACN1.EngMaster.Models.User;
import com.DACN1.EngMaster.Services.TranslationService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.io.IOException;

@Controller
public class TranslateController {
    private final TranslationService translations;

    public TranslateController(TranslationService translations) {
        this.translations = translations;
    }

    @GetMapping({"/MainUI/VoiceToText", "/MainUI/TextToVoice"})
    public String redirectSpeechTools() {
        return "redirect:/MainUI/Translate";
    }

    @GetMapping("/MainUI/Translate")
    public String showTranslator(HttpSession session, Model model) {
        if (!(session.getAttribute("User") instanceof User user)) {
            return "redirect:/User/LogIn";
        }
        model.addAttribute("userId", user.getId());
        model.addAttribute("languages", TranslationService.LANGUAGES);
        model.addAttribute("maxLength", TranslationService.MAX_LENGTH);
        return "MainUI/Translate";
    }

    @PostMapping("/MainUI/Translate/result")
    public ResponseEntity<?> translate(@RequestBody Request request, HttpSession session) {
        if (!(session.getAttribute("User") instanceof User)) {
            return error(HttpStatus.UNAUTHORIZED, "Phiên đăng nhập đã hết. Hãy đăng nhập lại.");
        }
        if (request.text() == null || request.text().isBlank()
                || request.text().length() > TranslationService.MAX_LENGTH
                || !TranslationService.supports(request.source()) || !TranslationService.supports(request.target())) {
            return error(HttpStatus.BAD_REQUEST, "Hãy kiểm tra ngôn ngữ và độ dài của văn bản.");
        }

        try {
            return ResponseEntity.ok(new Result(translations.translate(request.text(), request.source(), request.target())));
        } catch (TranslationService.QuotaExceeded e) {
            return error(HttpStatus.TOO_MANY_REQUESTS, "Dịch vụ đã đạt giới hạn dịch. Hãy thử lại sau.");
        } catch (IOException e) {
            return error(HttpStatus.BAD_GATEWAY, "Dịch vụ dịch hiện không phản hồi. Hãy thử lại sau.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return error(HttpStatus.SERVICE_UNAVAILABLE, "Yêu cầu dịch đã bị gián đoạn. Hãy thử lại.");
        }
    }

    private ResponseEntity<ErrorMessage> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new ErrorMessage(message));
    }

    public record Request(String text, String source, String target) {}
    private record Result(String translation) {}
    private record ErrorMessage(String message) {}
}
