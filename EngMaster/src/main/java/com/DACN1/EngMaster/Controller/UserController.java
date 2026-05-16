package com.DACS4.EngMaster.Controller;

import com.DACS4.EngMaster.Models.User;
import com.DACS4.EngMaster.Services.UserServiceImp;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.Map;

@Controller
@RequestMapping("/User")
public class UserController {

    private final UserServiceImp userServiceImp;

    @Autowired
    public UserController(UserServiceImp userServiceImp) {
        this.userServiceImp = userServiceImp;
    }

    // ======== LOGIN PAGE ========
    @GetMapping("/LogIn")
    public String showLogInPage(Model model) {
        model.addAttribute("User", new User());
        return "User/LogIn";
    }

    // ======== SIGNUP PAGE ========
    @GetMapping("/SignUp")
    public String showSignUpPage(Model model) {
        model.addAttribute("User", new User());
        return "User/SignUp";  // TRẢ VỀ TRANG SIGNUP RIÊNG
    }

    // ======== SIGNUP HANDLE ========
    @PostMapping("/SignUp")
    public String registerUser(@Valid @ModelAttribute("User") User user,
                               BindingResult result,
                               RedirectAttributes redirectAttributes) {

        if (result.hasErrors()) {
            return "User/SignUp";
        }

        boolean ok = userServiceImp.SaveUser(user);

        if (ok) {
            redirectAttributes.addFlashAttribute("successMsg", "Đăng ký thành công!");
            return "redirect:/User/LogIn";
        } else {
            redirectAttributes.addFlashAttribute("errorMsg", "Email hoặc username đã tồn tại!");
            return "redirect:/User/SignUp";
        }
    }

    @PostMapping(value = "/LogInUser")
    @ResponseBody
    public ResponseEntity<Map<String, String>> logInUser(@RequestBody  User user, HttpSession session,Model model) {
        System.out.println("Received login request for user: " + user);
        Map<String, String> response = new HashMap<>();
        try {
            User loggedInUser = userServiceImp.LogInUser(user);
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
