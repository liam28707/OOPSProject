package com.campus.hub.gui;

import com.campus.hub.exception.ClashException;
import com.campus.hub.model.Course;
import com.campus.hub.model.User;
import com.campus.hub.service.AuthService;
import com.campus.hub.storage.DataStore;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.GridLayout;
import java.time.DayOfWeek;
import java.util.HashMap;
import java.util.Map;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

/**
 * Common shell of the three role dashboards: a tabbed pane whose selected tab reloads its data
 * whenever it is shown. Also holds small static helpers shared by the panels.
 */
public abstract class BaseDashboard extends JPanel {
    private static final long serialVersionUID = 1L;

    protected final User user;
    protected final JTabbedPane tabs = new JTabbedPane();
    protected final transient AuthService auth;
    private final transient Map<Component, Runnable> reloaders = new HashMap<>();

    protected BaseDashboard(User user, AuthService auth) {
        super(new BorderLayout());
        this.user = user;
        this.auth = auth;
    }

    /** Creates the role's tabs. Called once by {@link DashboardFactory}. */
    public abstract void buildTabs();

    protected final void addTab(String title, JComponent panel, Runnable reload) {
        if (tabs.getParent() == null) {
            add(tabs, BorderLayout.CENTER);
            tabs.addChangeListener(e -> refresh());
        }
        reloaders.put(panel, reload);
        tabs.addTab(title, panel);
    }

    /** Reloads the data of the visible tab. */
    public void refresh() {
        Runnable r = reloaders.get(tabs.getSelectedComponent());
        if (r != null) {
            r.run();
        }
    }

    public JTabbedPane getTabs() {
        return tabs;
    }

    // ---------------------------------------------------------------- shared helpers

    /** Shows a checked exception as a message; clash exceptions list every violated rule. */
    static void showError(Component parent, Exception e) {
        String text = e.getMessage();
        if (e instanceof ClashException && !((ClashException) e).getViolations().isEmpty()) {
            text += "\n\n- " + String.join("\n- ", ((ClashException) e).getViolations());
        }
        JOptionPane.showMessageDialog(parent, text, "Smart Campus Hub", JOptionPane.ERROR_MESSAGE);
    }

    static void showInfo(Component parent, String text) {
        JOptionPane.showMessageDialog(parent, text, "Smart Campus Hub", JOptionPane.INFORMATION_MESSAGE);
    }

    /** Shows a label/field form in a dialog; true when the user pressed OK. */
    static boolean form(Component parent, String title, String[] labels, JComponent[] fields) {
        JPanel p = new JPanel(new GridLayout(labels.length, 2, 6, 6));
        for (int i = 0; i < labels.length; i++) {
            p.add(new JLabel(labels[i]));
            p.add(fields[i]);
        }
        return JOptionPane.showConfirmDialog(parent, p, title, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION;
    }

    static JComboBox<DayOfWeek> dayCombo() {
        return new JComboBox<>(new DayOfWeek[]{DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY});
    }

    static JComboBox<Integer> periodCombo() {
        return new JComboBox<>(new Integer[]{1, 2, 3, 4, 5, 6});
    }

    private static final Color[] PALETTE = {
        new Color(0xBBDEFB), new Color(0xC8E6C9), new Color(0xFFE0B2), new Color(0xE1BEE7),
        new Color(0xFFF9C4), new Color(0xB2EBF2), new Color(0xF8BBD0), new Color(0xD7CCC8),
        new Color(0xDCEDC8), new Color(0xC5CAE9), new Color(0xFFCCBC), new Color(0xCFD8DC)};

    /** A distinct pastel colour per course (by its position in the course list). */
    static Color colorFor(Course course) {
        int i = DataStore.getInstance().courses().findAll().indexOf(course);
        return PALETTE[Math.floorMod(i < 0 ? course.getCode().hashCode() : i, PALETTE.length)];
    }

    static JTable table(DefaultTableModel model) {
        JTable t = new JTable(model);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setAutoCreateRowSorter(true);
        t.setRowHeight(24);
        return t;
    }

    /** Row of the selected table line in model coordinates, or -1. */
    static int selectedRow(JTable t) {
        int v = t.getSelectedRow();
        return v < 0 ? -1 : t.convertRowIndexToModel(v);
    }

    /** A table model whose cells cannot be edited. */
    static class ReadOnlyModel extends DefaultTableModel {
        private static final long serialVersionUID = 1L;

        ReadOnlyModel(String... columns) {
            super(columns, 0);
        }

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    }
}
