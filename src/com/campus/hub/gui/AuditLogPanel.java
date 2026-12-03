package com.campus.hub.gui;

import com.campus.hub.constraint.ConstraintSet;
import com.campus.hub.engine.Conflict;
import com.campus.hub.engine.ConflictReporter;
import com.campus.hub.exception.CampusException;
import com.campus.hub.model.AuditEntry;
import com.campus.hub.service.AuditService;
import com.campus.hub.service.ExportService;
import com.campus.hub.storage.DataStore;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.nio.file.Path;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;

/** Audit log (newest first) and the conflict report of the current timetable. */
public final class AuditLogPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private final BaseDashboard.ReadOnlyModel model = new BaseDashboard.ReadOnlyModel("Time", "User", "Action", "Details");
    private final JTable table = BaseDashboard.table(model);
    private final BaseDashboard.ReadOnlyModel conflicts = new BaseDashboard.ReadOnlyModel("Class", "Rule", "Problem");

    public AuditLogPanel() {
        super(new BorderLayout(6, 6));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        JScrollPane auditScroll = new JScrollPane(table);
        auditScroll.setBorder(BorderFactory.createTitledBorder("Audit log"));
        JScrollPane conflictScroll = new JScrollPane(BaseDashboard.table(conflicts));
        conflictScroll.setBorder(BorderFactory.createTitledBorder("Conflict report (current timetable)"));
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, auditScroll, conflictScroll);
        split.setResizeWeight(0.7);
        add(split, BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton refresh = new JButton("Refresh");
        refresh.addActionListener(e -> refresh());
        JButton export = new JButton("Export audit log CSV");
        export.addActionListener(e -> onExport());
        buttons.add(refresh);
        buttons.add(export);
        add(buttons, BorderLayout.SOUTH);
    }

    public void refresh() {
        model.setRowCount(0);
        List<AuditEntry> entries = AuditService.getInstance().getEntries();
        for (int i = entries.size() - 1; i >= 0; i--) {
            AuditEntry e = entries.get(i);
            model.addRow(new Object[]{e.getTimestamp().withNano(0).toString().replace('T', ' '),
                    e.getUsername(), e.getAction(), e.getDetails()});
        }
        conflicts.setRowCount(0);
        List<Conflict> found = new ConflictReporter().report(DataStore.getInstance().getTimetable(),
                ConstraintSet.defaultSet());
        if (found.isEmpty()) {
            conflicts.addRow(new Object[]{"-", "-", "No conflicts in the current timetable"});
        }
        for (Conflict c : found) {
            conflicts.addRow(new Object[]{c.getEntry().toString(), c.getConstraintName(), c.getMessage()});
        }
    }

    private void onExport() {
        Path file = Path.of("exports", "audit_log.csv");
        try {
            new ExportService().exportAuditLog(file);
            BaseDashboard.showInfo(this, "Audit log exported to\n" + file.toAbsolutePath());
        } catch (CampusException e) {
            BaseDashboard.showError(this, e);
        }
    }
}
