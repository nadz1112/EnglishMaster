package com.DA.EngMaster.Controller;

import com.DA.EngMaster.Services.AdminAccounts;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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

    @GetMapping("/GetAccounts/{id}")
    public ResponseEntity<AdminAccounts.Account> getAccount(@PathVariable Long id, HttpSession session) {
        AdminUiController.requireAdmin(session);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(accounts.find(id));
    }

    @PutMapping(path = "/GetAccounts/{id}/lock", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<AdminAccounts.Account> setLocked(@PathVariable Long id, @RequestBody LockForm form,
                                                            HttpSession session) {
        AdminUiController.requireAdmin(session);
        if (form.locked() == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Specify the lock state.");
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(accounts.setLocked(id, form.locked()));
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

    record LockForm(Boolean locked) {}

    record AccountForm(String userName, String email, String role, String password) {}
}
