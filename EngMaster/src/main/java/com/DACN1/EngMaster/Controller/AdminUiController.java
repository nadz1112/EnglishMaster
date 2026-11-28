package com.DACN1.EngMaster.Controller;

import com.DACN1.EngMaster.Models.User;
import com.DACN1.EngMaster.Services.AdminAccounts;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class AdminUiController {
    private final AdminAccounts accounts;

    public AdminUiController(AdminAccounts accounts) {
        this.accounts = accounts;
    }

    @GetMapping("/MainUI/ManageAccount")
    public String accounts(Model model, HttpSession session, HttpServletResponse response) {
        return render("accounts", model, session, response);
    }

    @GetMapping("/MainUI/AdminPage")
    public String approval(Model model, HttpSession session, HttpServletResponse response) {
        return render("approval", model, session, response);
    }

    @GetMapping("/MainUI/AdminDashboard")
    public String dashboard(Model model, HttpSession session, HttpServletResponse response) {
        return render("dashboard", model, session, response);
    }

    private String render(String page, Model model, HttpSession session, HttpServletResponse response) {
        if (!(session.getAttribute("User") instanceof User user) || user.getId() == null) {
            return "redirect:/User/LogIn";
        }
        if (!"admin".equals(user.getRole())) return "redirect:/MainUI";
        response.setHeader("Cache-Control", "no-store");
        model.addAttribute("admin", user);
        model.addAttribute("page", page);
        model.addAttribute("title", switch (page) {
            case "accounts" -> "Account Management";
            case "approval" -> "Instructor Approval";
            default -> "Dashboard";
        });
        model.addAttribute("overview", accounts.overview());
        return "MainUI/ManageAccount";
    }

    static void requireAdmin(HttpSession session) {
        if (!(session.getAttribute("User") instanceof User user) || user.getId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        if (!"admin".equals(user.getRole())) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }
}
