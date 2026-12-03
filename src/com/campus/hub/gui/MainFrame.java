package com.campus.hub.gui;

import com.campus.hub.event.EventPublisher;
import com.campus.hub.event.NotificationInbox;
import com.campus.hub.model.User;
import com.campus.hub.service.AuthService;
import com.campus.hub.storage.DataStore;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;

/** Main window: header with the notification bell and Logout, and the role dashboard below. */
public final class MainFrame extends JFrame {
    private static final long serialVersionUID = 1L;

    private User user;
    private JTabbedPane tabs;
    private NotificationBell bell;
    private final transient AuthService auth;

    public MainFrame(AuthService auth) {
        super("Smart Campus Hub");
        this.auth = auth;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
    }

    public void showDashboard(User u) {
        this.user = u;
        setTitle("Smart Campus Hub - " + u.getDashboardTitle());
        BaseDashboard dashboard = DashboardFactory.create(u, auth);
        tabs = dashboard.getTabs();

        EventPublisher publisher = EventPublisher.getInstance();
        bell = new NotificationBell(NotificationInbox.forUser(u, publisher), dashboard::refresh);
        publisher.subscribe(bell);

        JLabel welcome = new JLabel(u.getDashboardTitle() + "  |  " + u.getName() + " (" + u.getRole() + ")");
        welcome.setFont(welcome.getFont().deriveFont(Font.BOLD, 15f));
        JButton logout = new JButton("Logout");
        logout.addActionListener(e -> onLogout());
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.add(bell);
        right.add(logout);
        JPanel header = new JPanel(new BorderLayout());
        header.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        header.add(welcome, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);

        getContentPane().removeAll();
        getContentPane().add(header, BorderLayout.NORTH);
        getContentPane().add(dashboard, BorderLayout.CENTER);
        setSize(1180, 760);
        setLocationRelativeTo(null);
        setVisible(true);
        if (tabs.getTabCount() > 0) {
            dashboard.refresh();
        }
    }

    private void onLogout() {
        EventPublisher.getInstance().unsubscribe(bell);
        auth.logout();
        dispose();
        new LoginFrame(new AuthService(DataStore.getInstance())).setVisible(true);
    }

    public User getUser() {
        return user;
    }
}
