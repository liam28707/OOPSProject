package com.campus.hub.service;

import com.campus.hub.event.CampusEvent;
import com.campus.hub.event.CampusEventListener;
import com.campus.hub.model.AuditEntry;
import com.campus.hub.model.User;
import com.campus.hub.storage.DataStore;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Singleton audit trail. Every entry is appended to {@code data/audit.log} (one line each).
 * It also observes campus events, so published events are audited automatically.
 */
public final class AuditService implements CampusEventListener {
    private static AuditService instance;

    private final List<AuditEntry> entries = new ArrayList<>();
    private Path loadedFrom;

    private AuditService() {
    }

    public static synchronized AuditService getInstance() {
        if (instance == null) {
            instance = new AuditService();
        }
        return instance;
    }

    /** Records an action. {@code user == null} is written as "anonymous" (for failed logins). */
    public synchronized void log(User user, String action, String details) {
        record(user == null ? "anonymous" : user.getUsername(), action, details);
    }

    @Override
    public void onEvent(CampusEvent event) {
        record("system", "EVENT_" + event.getType(), event.getMessage());
    }

    public synchronized List<AuditEntry> getEntries() {
        syncWithFile();
        return List.copyOf(entries);
    }

    private synchronized void record(String username, String action, String details) {
        syncWithFile();
        AuditEntry e = new AuditEntry(LocalDateTime.now(), username, action, details.replace('\n', ' '));
        entries.add(e);
        try (BufferedWriter w = Files.newBufferedWriter(logFile(), StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            w.write(e.toString());
            w.newLine();
        } catch (IOException ex) {
            // The audit trail must never stop the user's action; the entry stays in memory.
            System.err.println("Audit log write failed: " + ex.getMessage());
        }
    }

    /** (Re)loads earlier entries when the data directory changes, for example on first use. */
    private void syncWithFile() {
        Path file = logFile();
        if (file.equals(loadedFrom)) {
            return;
        }
        loadedFrom = file;
        entries.clear();
        try {
            if (Files.exists(file)) {
                for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                    String[] p = line.split(" \\| ", 4);
                    if (p.length == 4) {
                        entries.add(new AuditEntry(LocalDateTime.parse(p[0]), p[1], p[2], p[3]));
                    }
                }
            } else {
                Files.createDirectories(file.toAbsolutePath().getParent());
            }
        } catch (IOException | RuntimeException ex) {
            System.err.println("Audit log read failed: " + ex.getMessage());
        }
    }

    private static Path logFile() {
        return DataStore.getInstance().getDataDir().resolve("audit.log");
    }
}
