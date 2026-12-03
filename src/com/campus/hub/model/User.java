package com.campus.hub.model;

import com.campus.hub.util.PasswordHasher;
import java.io.Serializable;
import java.util.Objects;

/** Abstract base of every account. Only a salted hash of the password is kept. */
public abstract class User implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private String name;
    private final String username;
    private String passwordHash;
    private String email;

    protected User(String id, String name, String username, String password, String email) {
        this.id = id;
        this.name = name;
        this.username = username;
        this.passwordHash = PasswordHasher.hash(password);
        this.email = email;
    }

    public boolean checkPassword(String password) {
        return PasswordHasher.matches(password, passwordHash);
    }

    public void changePassword(String oldPassword, String newPassword) {
        if (!checkPassword(oldPassword)) {
            throw new IllegalArgumentException("Old password does not match");
        }
        passwordHash = PasswordHasher.hash(newPassword);
    }

    public abstract Role getRole();

    public abstract String getDashboardTitle();

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof User && ((User) o).id.equals(id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return name;
    }
}
