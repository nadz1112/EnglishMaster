package com.DA.EngMaster.Controller;

import com.DA.EngMaster.Models.User;
import com.DA.EngMaster.Services.UserServiceImp;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

@Controller
@RequestMapping("/User")
public class UserController {

    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z0-9_.-]+$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private final UserServiceImp userServiceImp;

    @Autowired
    public UserController(UserServiceImp userServiceImp) {
        this.userServiceImp = userServiceImp;
    }

    // ======== LOGIN PAGE ========
    @GetMapping("/LogIn")
    public String showLogInPage(Model model) {
        return renderAuthPage(model, false);
    }

    // ======== SIGNUP PAGE ========
    @GetMapping("/SignUp")
    public String showSignUpPage(Model model) {
        return renderAuthPage(model, true);
    }

    private String renderAuthPage(Model model, boolean showRegister) {
        if (!model.containsAttribute("User")) {
            model.addAttribute("User", new User());
        }
        model.addAttribute("showRegister", showRegister);
        return "User/LogIn";
    }

    // ======== SIGNUP HANDLE ========
    @PostMapping("/SignUp")
    public String registerUser(@ModelAttribute("User") User user,
                               Model model,
                               RedirectAttributes redirectAttributes) {
        String userName = user.getUserName() == null ? "" : user.getUserName().strip();
        String email = user.getEmail() == null ? "" : user.getEmail().strip();
        String password = user.getPassWord() == null ? "" : user.getPassWord();

        String validationError = validateSignUp(userName, email, password);
        if (validationError != null) {
            user.setUserName(userName);
            user.setEmail(email);
            user.setPassWord("");
            model.addAttribute("errorMsg", validationError);
            model.addAttribute("showRegister", true);
            return "User/LogIn";
        }

        user.setId(null);
        user.setUserName(userName);
        user.setEmail(email);
        user.setRole("learner");
        boolean ok = userServiceImp.SaveUser(user);

        if (ok) {
            redirectAttributes.addFlashAttribute("successMsg", "Đăng ký thành công!");
            return "redirect:/User/LogIn";
        } else {
            redirectAttributes.addFlashAttribute("errorMsg", "Email hoặc username đã tồn tại!");
            return "redirect:/User/SignUp";
        }
    }

    private static String validateSignUp(String userName, String email, String password) {
        if (userName.isEmpty() || email.isEmpty() || password.isBlank()) {
            return "Vui lòng nhập đầy đủ tên đăng nhập, email và mật khẩu.";
        }
        if (userName.length() < 3 || userName.length() > 80 || !USERNAME_PATTERN.matcher(userName).matches()) {
            return "Tên đăng nhập phải từ 3–80 ký tự và chỉ gồm chữ cái, số, '.', '_' hoặc '-'.";
        }
        if (email.length() > 254 || !EMAIL_PATTERN.matcher(email).matches()) {
            return "Định dạng email không hợp lệ.";
        }
        if (password.length() < 6 || password.length() > 128) {
            return "Mật khẩu phải từ 6 đến 128 ký tự.";
        }
        return null;
    }

    @PostMapping(value = "/LogInUser")
    @ResponseBody
    public ResponseEntity<Map<String, String>> logInUser(@RequestBody  User user, HttpSession session,Model model) {
        Map<String, String> response = new HashMap<>();
        try {
            User loggedInUser = userServiceImp.LogInUser(user);
            if (loggedInUser != null && loggedInUser.isLocked()) {
                response.put("status", "error");
                response.put("message", "Tài khoản đã bị khóa. Vui lòng liên hệ quản trị viên.");
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
            }
            if (loggedInUser != null) {
                session.setAttribute("User", loggedInUser);
                model.addAttribute("User",loggedInUser);
                response.put("status", "success");
                response.put("redirectUrl", "/MainUI");

                return ResponseEntity.ok(response);
            } else {
                response.put("status", "error");
                response.put("message", "Invalid username or password.");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }
        } catch (Exception e) {
            e.printStackTrace();
            response.put("status", "error");
            response.put("message", "An unexpected error occurred. Please try again.");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }
}
