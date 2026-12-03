package com.campus.hub.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.campus.hub.exception.AuthenticationException;
import com.campus.hub.exception.InvalidInputException;
import com.campus.hub.exception.UnauthorizedActionException;
import com.campus.hub.model.Faculty;
import com.campus.hub.model.Role;
import com.campus.hub.model.User;
import com.campus.hub.storage.DataStore;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AuthServiceTest {
    @TempDir
    Path dir;
    private AuthService auth;

    @BeforeEach
    void setUp() throws Exception {
        auth = new AuthService(DataStore.initialize(dir));
    }

    @Test
    void goodLogin() throws Exception {
        User u = auth.login("admin", "pass123");
        assertEquals(Role.ADMIN, u.getRole());
        assertEquals(u, auth.getCurrentUser());
        assertTrue(AuditService.getInstance().getEntries().stream()
                .anyMatch(e -> e.getAction().equals("LOGIN") && e.getUsername().equals("admin")));
    }

    @Test
    void wrongPasswordIsRejectedAndAudited() {
        assertThrows(AuthenticationException.class, () -> auth.login("faculty1", "wrong"));
        assertThrows(AuthenticationException.class, () -> auth.login("nobody", "pass123"));
        assertTrue(AuditService.getInstance().getEntries().stream()
                .anyMatch(e -> e.getAction().equals("LOGIN_FAILED") && e.getDetails().equals("faculty1")));
    }

    @Test
    void blankInputIsInvalid() {
        InvalidInputException ex = assertThrows(InvalidInputException.class, () -> auth.login(" ", "pass123"));
        assertEquals("username", ex.getField());
        assertThrows(InvalidInputException.class, () -> auth.login("admin", ""));
    }

    @Test
    void studentIsBlockedFromAdminAction() throws Exception {
        auth.login("student1", "pass123");
        assertThrows(UnauthorizedActionException.class, () -> auth.requireRole(Role.ADMIN));
        Faculty f = new Faculty("F9", "New", "faculty9", "pass123", "f9@campus.edu", "CS");
        assertThrows(UnauthorizedActionException.class, () -> auth.register(f));
        auth.logout();
        auth.login("admin", "pass123");
        assertDoesNotThrow(() -> auth.register(f));
    }

    @Test
    void passwordsAreStoredHashed() {
        User u = DataStore.getInstance().users().findById("admin");
        assertFalse(u.getPasswordHash().contains("pass123"));
        assertTrue(u.checkPassword("pass123"));
    }

    @Test
    void saveThenLoadReturnsIdenticalData() throws Exception {
        DataStore before = DataStore.getInstance();
        before.saveAll();
        DataStore after = DataStore.initialize(dir);
        assertEquals(before.users().findAll(), after.users().findAll());
        assertEquals(before.courses().findAll(), after.courses().findAll());
        assertEquals(before.rooms().findAll(), after.rooms().findAll());
        assertEquals(before.groups().findAll(), after.groups().findAll());
        assertEquals(15, after.users().findAll().size());
        // references are relinked to one shared copy after loading
        assertTrue(after.courses().findById("CS201").getTeacher() == after.users().findById("faculty1"));
    }
}
