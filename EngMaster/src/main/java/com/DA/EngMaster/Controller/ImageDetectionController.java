package com.DA.EngMaster.Controller;

import com.DA.EngMaster.Models.User;
import com.DA.EngMaster.Services.PersonalVocabService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Controller
@RequestMapping("/MainUI")
public class ImageDetectionController {

    private static final int MAX_IMAGE_PAYLOAD_CHARS = 15_000_000;
    private static final String AI_KEY_HEADER = "X-AI-Service-Key";

    private final String flaskUrl;
    private final String aiServiceKey;
    private final RestTemplate restTemplate;
    private final PersonalVocabService personalVocabService;

    public ImageDetectionController(PersonalVocabService personalVocabService,
                                    @Value("${ai.service.url}") String flaskUrl,
                                    @Value("${ai.service.key:}") String aiServiceKey) {
        this.personalVocabService = personalVocabService;
        this.flaskUrl = flaskUrl.replaceAll("/+$", "");
        this.aiServiceKey = aiServiceKey == null ? "" : aiServiceKey.trim();
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(60000);
        this.restTemplate = new RestTemplate(factory);
    }

    private boolean isLearner(User user) {
        return user != null && user.getId() != null && "learner".equalsIgnoreCase(user.getRole());
    }

    @GetMapping("/ImageDetection")
    public String imageDetectionPage(HttpSession session, Model model) {
        User user = (User) session.getAttribute("User");
        if (user == null) {
            return "redirect:/User/LogIn";
        }
        if (!isLearner(user)) {
            return "redirect:/MainUI";
        }
        model.addAttribute("user", user);
        return "MainUI/ImageDetection";
    }

    @GetMapping("/api/topics")
    @ResponseBody
    public ResponseEntity<Map> getTopics(HttpSession session) {
        ResponseEntity<Map> denied = guardLearner(session);
        if (denied != null) {
            return denied;
        }
        return proxyGet("/api/topics");
    }

    @GetMapping("/api/model-info")
    @ResponseBody
    public ResponseEntity<Map> getModelInfo(HttpSession session) {
        ResponseEntity<Map> denied = guardLearner(session);
        if (denied != null) {
            return denied;
        }
        return proxyGet("/api/model-info");
    }

    private ResponseEntity<Map> guardLearner(HttpSession session) {
        User user = (User) session.getAttribute("User");
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("success", false, "error", "Chưa đăng nhập"));
        }
        if (!isLearner(user)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("success", false, "error", "Chức năng chỉ dành cho Học viên"));
        }
        return null;
    }

    private HttpHeaders aiHeaders() {
        HttpHeaders headers = new HttpHeaders();
        if (!aiServiceKey.isEmpty()) {
            headers.set(AI_KEY_HEADER, aiServiceKey);
        }
        return headers;
    }

    private ResponseEntity<Map> proxyGet(String path) {
        try {
            ResponseEntity<Map> flaskResponse = restTemplate.exchange(
                    flaskUrl + path,
                    HttpMethod.GET,
                    new HttpEntity<>(aiHeaders()),
                    Map.class
            );
            return ResponseEntity.ok(flaskResponse.getBody());
        } catch (ResourceAccessException e) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("success", false, "error", "AI service chưa khởi động. Hãy chạy Flask server."));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("success", false, "error", e.getMessage()));
        }
    }

    @SuppressWarnings("unchecked")
    @PostMapping("/api/detect")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> detectImage(
            @RequestBody(required = false) Map<String, Object> requestBody,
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

        if (requestBody == null || !(requestBody.get("image") instanceof String img)
                || img.isBlank() || img.length() > MAX_IMAGE_PAYLOAD_CHARS) {
            return ResponseEntity.badRequest()
                    .body(Map.of("success", false, "error", "Thiếu dữ liệu ảnh hoặc ảnh vượt quá dung lượng cho phép."));
        }

        try {
            HttpHeaders headers = aiHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            ResponseEntity<Map> flaskResponse = restTemplate.postForEntity(
                    flaskUrl + "/api/detect",
                    entity,
                    Map.class
            );

            Map<String, Object> body = new LinkedHashMap<>();
            if (flaskResponse.getBody() != null) {
                body.putAll(flaskResponse.getBody());
            }

            Set<String> savedWords = personalVocabService.getSavedWordsLowercase(user.getId());
            annotateSavedFlag(body.get("vocabulary"), savedWords);
            annotateSavedFlag(body.get("detections"), savedWords);
            if (body.get("grouped_by_topic") instanceof List<?> groups) {
                for (Object gObj : groups) {
                    if (gObj instanceof Map<?, ?> groupMap) {
                        annotateSavedFlag(groupMap.get("items"), savedWords);
                    }
                }
            }
            body.put("notebookCount", savedWords.size());

            return ResponseEntity.ok(body);

        } catch (HttpClientErrorException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("success", false, "error", "Dữ liệu ảnh không hợp lệ hoặc không thể đọc ảnh."));
        } catch (HttpServerErrorException e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .body(Map.of("success", false, "error", "Dịch vụ AI gặp sự cố khi xử lý ảnh."));
        } catch (ResourceAccessException e) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of(
                            "success", false,
                            "error", "AI service chưa khởi động. Hãy chạy Flask server."
                    ));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("success", false, "error", e.getMessage()));
        }
    }

    @SuppressWarnings("unchecked")
    private void annotateSavedFlag(Object listObj, Set<String> savedWords) {
        if (!(listObj instanceof List<?> items)) {
            return;
        }
        for (Object itemObj : items) {
            if (itemObj instanceof Map<?, ?> rawMap) {
                Map<String, Object> item = (Map<String, Object>) rawMap;
                Object word = item.get("word");
                if (word != null) {
                    item.put("saved", savedWords.contains(word.toString().trim().toLowerCase()));
                }
            }
        }
    }
}
