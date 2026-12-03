package com.campus.hub.model;

import java.io.Serializable;
import java.time.LocalDateTime;

/** A notice-board post. {@code audience == null} means everyone. */
public class Notice implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String title;
    private final String body;
    private final User author;
    private final LocalDateTime postedAt;
    private final Role audience;

    public Notice(String id, String title, String body, User author, LocalDateTime postedAt, Role audience) {
        this.id = id;
        this.title = title;
        this.body = body;
        this.author = author;
        this.postedAt = postedAt;
        this.audience = audience;
    }

    /** Admins and the author see everything; others see notices for everyone or for their role. */
    public boolean isVisibleTo(User user) {
        return audience == null || user.getRole() == Role.ADMIN
                || user.getRole() == audience || user.equals(author);
    }

    public String getAudienceLabel() {
        return audience == null ? "Everyone" : audience.name();
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getBody() {
        return body;
    }

    public User getAuthor() {
        return author;
    }

    public LocalDateTime getPostedAt() {
        return postedAt;
    }

    public Role getAudience() {
        return audience;
    }
}
