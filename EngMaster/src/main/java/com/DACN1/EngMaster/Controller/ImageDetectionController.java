<<<<<<< HEAD
// ============================================================
// FILE: Controller/ImageDetectionController.java
// MỤC ĐÍCH: Nhận request từ browser → proxy sang Flask 5000
//           → trả kết quả về browser
// KHÔNG để browser gọi thẳng Flask (khác port = CORS phức tạp)
// ============================================================
package com.DACN1.EngMaster.Controller;

import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.ResourceAccessException;

import jakarta.servlet.http.HttpSession;
import java.util.Map;

@Controller
@RequestMapping("/MainUI")
public class ImageDetectionController {

    // Flask chạy local cùng máy, port 5000
    private static final String FLASK_URL = "http://localhost:5000";

    private final RestTemplate restTemplate = new RestTemplate();

    // -------------------------------------------------------
    // GET /MainUI/ImageDetection → trả về trang HTML
    // -------------------------------------------------------
    @GetMapping("/ImageDetection")
    public String imageDetectionPage(HttpSession session, Model model) {
        Object user = session.getAttribute("User");
        if (user == null) {
            return "redirect:/";  // chưa đăng nhập → về trang login
        }
        model.addAttribute("User", user);
        return "MainUI/ImageDetection";
    }

    // -------------------------------------------------------
    // POST /MainUI/api/detect → gọi Flask → trả JSON
    // -------------------------------------------------------
    @PostMapping("/api/detect")
    @ResponseBody
    public ResponseEntity<Map> detectImage(
            @RequestBody Map<String, Object> requestBody,
            HttpSession session) {

        if (session.getAttribute("User") == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("success", false, "error", "Chưa đăng nhập"));
        }

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            ResponseEntity<Map> flaskResponse = restTemplate.postForEntity(
                    FLASK_URL + "/api/detect",
                    entity,
                    Map.class
            );

            return ResponseEntity.ok(flaskResponse.getBody());

        } catch (ResourceAccessException e) {
            // Flask chưa chạy
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of(
                            "success", false,
                            "error",   "AI service chưa khởi động. Hãy chạy Flask server."
                    ));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("success", false, "error", e.getMessage()));
        }
    }
}
=======
package com.DACN1.EngMaster.Controller;

public class ImageDetectionController {
}
>>>>>>> 59462830bab1ceb14b3d4a693bd1e15acbcb4aab
