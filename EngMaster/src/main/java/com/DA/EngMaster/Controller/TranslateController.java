package com.DA.EngMaster.Controller;

import com.DA.EngMaster.Models.User;
import com.DA.EngMaster.Services.TranslationService;
import jakarta.servlet.http.HttpSession;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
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
    private final MessageSource messages;

    public TranslateController(TranslationService translations, MessageSource messages) {
        this.translations = translations;
        this.messages = messages;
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
            return error(HttpStatus.UNAUTHORIZED, "ui.translation.session");
        }
        if (request.text() == null || request.text().isBlank()
                || request.text().length() > TranslationService.MAX_LENGTH
                || !TranslationService.supports(request.source()) || !TranslationService.supports(request.target())) {
            return error(HttpStatus.BAD_REQUEST, "ui.translation.invalid");
        }

        try {
            return ResponseEntity.ok(new Result(translations.translate(request.text(), request.source(), request.target())));
        } catch (TranslationService.QuotaExceeded e) {
            return error(HttpStatus.TOO_MANY_REQUESTS, "ui.translation.limit");
        } catch (IOException e) {
            return error(HttpStatus.BAD_GATEWAY, "ui.translation.unavailable");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return error(HttpStatus.SERVICE_UNAVAILABLE, "ui.translation.interrupted");
        }
    }

    private ResponseEntity<ErrorMessage> error(HttpStatus status, String key) {
        String message = messages.getMessage(key, null, LocaleContextHolder.getLocale());
        return ResponseEntity.status(status).body(new ErrorMessage(message));
    }

    public record Request(String text, String source, String target) {}
    private record Result(String translation) {}
    private record ErrorMessage(String message) {}
}
