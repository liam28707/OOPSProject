package com.campus.hub.service;

import com.campus.hub.exception.DataStorageException;
import com.campus.hub.model.AuditEntry;
import com.campus.hub.model.Exportable;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Writes CSV files (normally into {@code exports/}). */
public class ExportService {

    public void exportCsv(Exportable data, Path file) throws DataStorageException {
        write(file, data.toCsv());
    }

    public void exportAuditLog(Path file) throws DataStorageException {
        StringBuilder sb = new StringBuilder("Timestamp,User,Action,Details\n");
        for (AuditEntry e : AuditService.getInstance().getEntries()) {
            sb.append(e.getTimestamp().withNano(0)).append(',').append(e.getUsername()).append(',')
                    .append(e.getAction()).append(",\"").append(e.getDetails().replace("\"", "\"\"")).append("\"\n");
        }
        write(file, sb.toString());
    }

    private static void write(Path file, String text) throws DataStorageException {
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            try (BufferedWriter w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                w.write(text);
            }
        } catch (IOException e) {
            throw new DataStorageException("Could not export to " + file + ": " + e.getMessage(), e);
        }
    }
}
