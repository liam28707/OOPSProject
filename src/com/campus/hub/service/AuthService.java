package com.campus.hub.service;

import com.campus.hub.exception.AuthenticationException;
import com.campus.hub.exception.DataStorageException;
import com.campus.hub.exception.InvalidInputException;
import com.campus.hub.exception.UnauthorizedActionException;
import com.campus.hub.model.Role;
import com.campus.hub.model.User;
import com.campus.hub.storage.DataStore;
import com.campus.hub.util.PasswordHasher;
import com.campus.hub.util.Validator;

/** Login, logout and role checks. Role checks live here, not only in the GUI. */
public class AuthService {
    private final DataStore store;
    private User current;

    public AuthService(DataStore store) {
        this.store = store;
    }

    public User login(String username, String password) throws InvalidInputException, AuthenticationException {
        Validator.requireNonBlank(username, "username");
        Validator.requireNonBlank(password, "password");
        User user = store.users().findById(username.trim());
        if (user == null || !PasswordHasher.matches(password, user.getPasswordHash())) {
            AuditService.getInstance().log(null, "LOGIN_FAILED", username);
            throw new AuthenticationException("Invalid username or password");
        }
        current = user;
        AuditService.getInstance().log(user, "LOGIN", "success");
        return user;
    }

    public void logout() {
        if (current != null) {
            AuditService.getInstance().log(current, "LOGOUT", "");
            current = null;
        }
    }

    public User getCurrentUser() {
        return current;
    }

    public void requireRole(Role role) throws UnauthorizedActionException {
        if (current == null || current.getRole() != role) {
            throw new UnauthorizedActionException("This action needs the " + role + " role");
        }
    }

    /** Adds a new account. Admin only; the username must be unused. */
    public void register(User user) throws UnauthorizedActionException, InvalidInputException, DataStorageException {
        requireRole(Role.ADMIN);
        Validator.requireNonBlank(user.getName(), "name");
        Validator.requireNonBlank(user.getUsername(), "username");
        Validator.requireEmail(user.getEmail());
        if (store.users().findById(user.getUsername()) != null) {
            throw new InvalidInputException("username", "Username " + user.getUsername() + " is already taken");
        }
        store.users().save(user);
        AuditService.getInstance().log(current, "REGISTER", user.getUsername() + " as " + user.getRole());
    }
}
