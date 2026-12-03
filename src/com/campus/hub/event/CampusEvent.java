package com.campus.hub.event;

import com.campus.hub.model.Role;
import com.campus.hub.model.Student;
import com.campus.hub.model.StudentGroup;
import com.campus.hub.model.User;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.Set;

/**
 * Something that happened, addressed either to roles (optionally narrowed to one student group)
 * or to one user by username.
 */
public class CampusEvent {
    private final EventType type;
    private final String message;
    private final Set<Role> audience;
    private final StudentGroup group;
    private final String recipient;
    private final LocalDateTime time = LocalDateTime.now();

    public CampusEvent(EventType type, String message, Set<Role> audience, StudentGroup group) {
        this(type, message, audience, group, null);
    }

    private CampusEvent(EventType type, String message, Set<Role> audience, StudentGroup group, String recipient) {
        this.type = type;
        this.message = message;
        this.audience = audience.isEmpty() ? EnumSet.noneOf(Role.class) : EnumSet.copyOf(audience);
        this.group = group;
        this.recipient = recipient;
    }

    /** An event for every user with one of the given roles. */
    public static CampusEvent forRoles(EventType type, String message, Set<Role> roles) {
        return new CampusEvent(type, message, roles, null, null);
    }

    /** An event for exactly one user. */
    public static CampusEvent forUser(EventType type, String message, User user) {
        return new CampusEvent(type, message, EnumSet.noneOf(Role.class), null, user.getUsername());
    }

    public boolean isFor(User user) {
        if (recipient != null) {
            return recipient.equals(user.getUsername());
        }
        if (!audience.contains(user.getRole())) {
            return false;
        }
        return group == null || !(user instanceof Student) || group.equals(((Student) user).getGroup());
    }

    public EventType getType() {
        return type;
    }

    public String getMessage() {
        return message;
    }

    public LocalDateTime getTime() {
        return time;
    }

    @Override
    public String toString() {
        return type + ": " + message;
    }
}
