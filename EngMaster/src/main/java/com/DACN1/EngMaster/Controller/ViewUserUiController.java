package com.DACN1.EngMaster.Controller;

import com.DACN1.EngMaster.Services.AdminAccounts;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
public class ViewUserUiController {
    private final AdminAccounts accounts;

    public ViewUserUiController(AdminAccounts accounts) {
        this.accounts = accounts;
    }

    @GetMapping("/GetAccounts")
    public ResponseEntity<List<AdminAccounts.Account>> getAccounts(HttpSession session) {
        AdminUiController.requireAdmin(session);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(accounts.overview().accounts());
    }

    @PostMapping("/GetAccounts")
    public ResponseEntity<Void> create(@RequestBody AccountForm form, HttpSession session) {
        AdminUiController.requireAdmin(session);
        accounts.save(null, form.userName(), form.email(), form.role(), form.password());
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/GetAccounts/{id}")
    public ResponseEntity<Void> update(@PathVariable Long id, @RequestBody AccountForm form, HttpSession session) {
        AdminUiController.requireAdmin(session);
        accounts.save(id, form.userName(), form.email(), form.role(), null);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<String> accountError(ResponseStatusException error) {
        return ResponseEntity.status(error.getStatusCode()).body(error.getReason());
    }

    record AccountForm(String userName, String email, String role, String password) {}
}
