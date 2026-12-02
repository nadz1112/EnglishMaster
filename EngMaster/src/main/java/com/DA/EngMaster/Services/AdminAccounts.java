package com.DA.EngMaster.Services;

import com.DA.EngMaster.Models.BecomeLecRequest;
import com.DA.EngMaster.Models.User;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.springframework.data.mongodb.core.query.Criteria.where;

@Service
public class AdminAccounts {
    private static final Set<String> MANAGED_ROLES = Set.of("learner", "lecturer");
    private final MongoTemplate mongo;
    private final UserService users;

    public AdminAccounts(MongoTemplate mongo, UserService users) {
        this.mongo = mongo;
        this.users = users;
    }

    public Overview overview() {
        long pendingCount = mongo.count(new Query(), BecomeLecRequest.class);
        var pendingUsers = new HashSet<>(mongo.query(BecomeLecRequest.class).distinct("userId").as(Long.class).all());
        var query = accountFields(Query.query(managed()).with(Sort.by("userName", "_id")));
        var accounts = mongo.find(query, User.class).stream()
                .map(user -> toAccount(user, pendingUsers.contains(user.getId())))
                .toList();
        long learners = accounts.stream().filter(account -> account.role().equals("learner")).count();
        return new Overview(accounts, learners, accounts.size() - learners, pendingCount);
    }

    public Account find(Long id) {
        return describe(mongo.findOne(accountFields(managedAccount(id)), User.class));
    }

    public Account setLocked(Long id, boolean locked) {
        var update = new Update().set("locked", locked);
        if (locked) {
            // A session from before the lock must stay invalid after unlocking.
            update.set("accessRevision", UUID.randomUUID().toString());
        }
        return describe(mongo.findAndModify(accountFields(managedAccount(id)), update,
                FindAndModifyOptions.options().returnNew(true), User.class));
    }

    private Account describe(User user) {
        if (user == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found.");
        boolean pending = !user.isLocked()
                && mongo.exists(Query.query(where("userId").is(user.getId())), BecomeLecRequest.class);
        return toAccount(user, pending);
    }

    private static Account toAccount(User user, boolean pending) {
        String status = user.isLocked() ? "locked" : (pending ? "pending" : "active");
        return new Account(user.getId(), user.getUserName(), user.getEmail(), user.getRole(), status, user.getJoinedAt());
    }

    private static Query accountFields(Query query) {
        query.fields().include("userName", "email", "role", "joinedAt", "locked");
        return query;
    }

    public void save(Long id, String userName, String email, String role, String password) {
        String name = userName == null ? "" : userName.strip();
        String address = email == null ? "" : email.strip();
        if (name.isEmpty() || name.length() > 80 || address.length() > 254
                || !address.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+") || role == null || !MANAGED_ROLES.contains(role)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Check the name, email and role.");
        }
        var duplicate = new Criteria().orOperator(where("userName").is(name), where("email").is(address));
        if (id != null) duplicate.and("_id").ne(id);
        if (mongo.exists(Query.query(duplicate), User.class)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This username or email is already in use.");
        }
        if (id == null) {
            if (password == null || password.isBlank() || password.length() < 8 || password.length() > 128) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Use a password between 8 and 128 characters.");
            }
            var account = new User();
            account.setUserName(name);
            account.setEmail(address);
            account.setRole(role);
            account.setPassWord(password);
            if (!users.SaveUser(account)) {
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Unable to create account.");
            }
            return;
        }
        var update = new Update().set("userName", name).set("email", address).set("role", role);
        if (mongo.updateFirst(managedAccount(id), update, User.class).getMatchedCount() == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found.");
        }
    }

    public boolean delete(Long id) {
        return mongo.exists(managedAccount(id), User.class) && users.DelUser(id);
    }

    private static Criteria managed() {
        return where("role").in(MANAGED_ROLES);
    }

    private static Query managedAccount(Long id) {
        return Query.query(managed().and("_id").is(id));
    }

    public record Account(Long id, String userName, String email, String role, String status, Date joinedAt) {}
    public record Overview(List<Account> accounts, long learners, long lecturers, long pending) {}
}
