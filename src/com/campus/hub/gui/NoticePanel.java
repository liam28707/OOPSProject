package com.campus.hub.gui;

import com.campus.hub.event.EventPublisher;
import com.campus.hub.exception.CampusException;
import com.campus.hub.model.Notice;
import com.campus.hub.model.Role;
import com.campus.hub.model.User;
import com.campus.hub.service.NoticeService;
import com.campus.hub.storage.DataStore;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;

/** Notice board: list with audience labels, the selected notice's text, Post and Delete. */
public final class NoticePanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm");

    private final User user;
    private final DefaultListModel<Notice> listModel = new DefaultListModel<>();
    private final JList<Notice> list = new JList<>(listModel);
    private final JTextArea body = new JTextArea();
    private final transient NoticeService service =
            new NoticeService(DataStore.getInstance(), EventPublisher.getInstance());

    public NoticePanel(User user) {
        super(new BorderLayout(6, 6));
        this.user = user;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer(new NoticeRenderer());
        list.addListSelectionListener(e -> {
            Notice n = list.getSelectedValue();
            body.setText(n == null ? "" : n.getBody());
        });
        body.setEditable(false);
        body.setLineWrap(true);
        body.setWrapStyleWord(true);
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, new JScrollPane(list), new JScrollPane(body));
        split.setResizeWeight(0.65);
        add(split, BorderLayout.CENTER);
        if (user.getRole() != Role.STUDENT) {
            JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
            JButton post = new JButton("Post notice");
            JButton delete = new JButton("Delete");
            post.addActionListener(e -> onPost());
            delete.addActionListener(e -> onDelete());
            buttons.add(post);
            buttons.add(delete);
            add(buttons, BorderLayout.SOUTH);
        }
    }

    public void reload() {
        listModel.clear();
        service.getFor(user).forEach(listModel::addElement);
        body.setText("");
    }

    private void onPost() {
        JTextField title = new JTextField(24);
        JTextArea text = new JTextArea(5, 24);
        text.setLineWrap(true);
        JComboBox<String> audience = new JComboBox<>(new String[]{"Everyone", "FACULTY", "STUDENT", "ADMIN"});
        if (!BaseDashboard.form(this, "Post notice", new String[]{"Title", "Text", "Audience"},
                new JComponent[]{title, new JScrollPane(text), audience})) {
            return;
        }
        String a = (String) audience.getSelectedItem();
        try {
            service.post(user, title.getText(), text.getText(), "Everyone".equals(a) ? null : Role.valueOf(a));
        } catch (CampusException e) {
            BaseDashboard.showError(this, e);
        }
        reload();
    }

    private void onDelete() {
        Notice n = list.getSelectedValue();
        if (n == null) {
            BaseDashboard.showInfo(this, "Select a notice first.");
            return;
        }
        try {
            service.delete(n.getId(), user);
        } catch (CampusException e) {
            BaseDashboard.showError(this, e);
        }
        reload();
    }

    /** One line per notice: title, audience label, author and date. */
    private static final class NoticeRenderer extends DefaultListCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getListCellRendererComponent(JList<?> l, Object value, int index, boolean selected,
                                                      boolean focus) {
            super.getListCellRendererComponent(l, value, index, selected, focus);
            Notice n = (Notice) value;
            setText("<html><b>" + n.getTitle() + "</b> &nbsp;<font color='#1565C0'>[" + n.getAudienceLabel()
                    + "]</font><br><small>" + n.getAuthor().getName() + " - " + n.getPostedAt().format(WHEN)
                    + "</small></html>");
            setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
            return this;
        }
    }
}
