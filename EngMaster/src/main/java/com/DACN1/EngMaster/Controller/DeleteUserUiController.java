package com.DACN1.EngMaster.Controller;

import com.DACN1.EngMaster.Services.AdminAccounts;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DeleteUserUiController {
    private final AdminAccounts accounts;

    public DeleteUserUiController(AdminAccounts accounts) {
        this.accounts = accounts;
    }

    @DeleteMapping("/DeleteUser/{userId}")
    public ResponseEntity<Void> delete(@PathVariable Long userId, HttpSession session) {
        AdminUiController.requireAdmin(session);
        return accounts.delete(userId) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }
}
