package com.campus.hub.gui;

import com.campus.hub.event.CampusEvent;
import com.campus.hub.event.CampusEventListener;
import com.campus.hub.event.NotificationInbox;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

/** Notification button with a red unread badge, fed by the user's {@link NotificationInbox} (Observer). */
public final class NotificationBell extends JPanel implements CampusEventListener {
    private static final long serialVersionUID = 1L;

    private final JLabel badge = new JLabel();
    private final transient NotificationInbox inbox;
    private final transient Runnable onAnyEvent;

    public NotificationBell(NotificationInbox inbox, Runnable onAnyEvent) {
        super(new FlowLayout(FlowLayout.RIGHT, 2, 0));
        this.inbox = inbox;
        this.onAnyEvent = onAnyEvent;
        JButton button = new JButton("Notifications");
        button.addActionListener(e -> showMessages());
        badge.setOpaque(true);
        badge.setBackground(new Color(0xD32F2F));
        badge.setForeground(Color.WHITE);
        badge.setFont(badge.getFont().deriveFont(Font.BOLD));
        badge.setBorder(BorderFactory.createEmptyBorder(2, 7, 2, 7));
        add(button);
        add(badge);
        updateBadge();
    }

    /** Events can come from any thread; the GUI is only touched on the EDT. */
    @Override
    public void onEvent(CampusEvent event) {
        SwingUtilities.invokeLater(() -> {
            updateBadge();
            onAnyEvent.run();
        });
    }

    private void updateBadge() {
        int n = inbox.unreadCount();
        badge.setText(String.valueOf(n));
        badge.setVisible(n > 0);
    }

    private void showMessages() {
        List<String> messages = inbox.getMessages();
        JList<String> list = new JList<>(messages.isEmpty()
                ? new String[]{"No notifications yet."} : messages.toArray(new String[0]));
        JScrollPane scroll = new JScrollPane(list);
        scroll.setPreferredSize(new java.awt.Dimension(460, 260));
        JOptionPane.showMessageDialog(this, scroll, "Notifications", JOptionPane.PLAIN_MESSAGE);
        inbox.markAllRead();
        updateBadge();
    }
}
