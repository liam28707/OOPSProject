package com.campus.hub.gui;

import com.campus.hub.event.EventPublisher;
import com.campus.hub.exception.CampusException;
import com.campus.hub.model.Admin;
import com.campus.hub.model.BookingStatus;
import com.campus.hub.model.Faculty;
import com.campus.hub.model.Role;
import com.campus.hub.model.Room;
import com.campus.hub.model.RoomBooking;
import com.campus.hub.model.TimeSlot;
import com.campus.hub.model.User;
import com.campus.hub.service.BookingService;
import com.campus.hub.storage.DataStore;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.time.DayOfWeek;
import java.util.Comparator;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableCellRenderer;

/** Faculty: request a room and follow requests. Admin: approve or reject pending requests. */
public final class BookingPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final int STATUS_COLUMN = 5;

    private final User user;
    private final BaseDashboard.ReadOnlyModel model =
            new BaseDashboard.ReadOnlyModel("ID", "Requester", "Room", "Slot", "Purpose", "Status", "Note");
    private final JTable table = BaseDashboard.table(model);
    private final transient BookingService service =
            new BookingService(DataStore.getInstance(), EventPublisher.getInstance());
    private final JComboBox<Room> room = new JComboBox<>();
    private final JComboBox<DayOfWeek> day = BaseDashboard.dayCombo();
    private final JComboBox<Integer> period = BaseDashboard.periodCombo();
    private final JTextField purpose = new JTextField(18);

    public BookingPanel(User user) {
        super(new BorderLayout(6, 6));
        this.user = user;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        table.setDefaultRenderer(Object.class, new StatusRenderer());
        add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        if (user.getRole() == Role.FACULTY) {
            JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT));
            form.setBorder(BorderFactory.createTitledBorder("Request a room for an extra class"));
            form.add(new JLabel("Room"));
            form.add(room);
            form.add(new JLabel("Day"));
            form.add(day);
            form.add(new JLabel("Period"));
            form.add(period);
            form.add(new JLabel("Purpose"));
            form.add(purpose);
            JButton request = new JButton("Request");
            request.addActionListener(e -> onRequest());
            form.add(request);
            add(form, BorderLayout.NORTH);
            buttons.add(new JLabel("My requests.  "));
        } else {
            JButton approve = new JButton("Approve");
            JButton reject = new JButton("Reject");
            approve.addActionListener(e -> onApprove());
            reject.addActionListener(e -> onReject());
            buttons.add(approve);
            buttons.add(reject);
        }
        JButton cancel = new JButton("Cancel booking");
        cancel.addActionListener(e -> onCancel());
        buttons.add(cancel);
        add(buttons, BorderLayout.SOUTH);
    }

    public void reload() {
        DataStore s = DataStore.getInstance();
        Object selectedRoom = room.getSelectedItem();
        room.removeAllItems();
        s.rooms().findAll().forEach(room::addItem);
        if (selectedRoom != null) {
            room.setSelectedItem(selectedRoom);
        }
        model.setRowCount(0);
        s.bookings().findAll().stream()
                .filter(b -> user.getRole() == Role.ADMIN || b.getRequester().equals(user))
                .sorted(Comparator.comparing((RoomBooking b) -> b.getStatus() != BookingStatus.PENDING)
                        .thenComparing(RoomBooking::getId))
                .forEach(b -> model.addRow(new Object[]{b.getId(), b.getRequester().getName(), b.getRoom().getName(),
                        b.getSlot(), b.getPurpose(), b.getStatus(), note(b)}));
    }

    private static String note(RoomBooking b) {
        if (b.getStatus() == BookingStatus.REJECTED) {
            return "Reason: " + b.getRejectReason();
        }
        return b.getDecidedBy() == null ? "" : "by " + b.getDecidedBy().getName();
    }

    private String selectedId() {
        int row = BaseDashboard.selectedRow(table);
        if (row < 0) {
            BaseDashboard.showInfo(this, "Select a booking first.");
            return null;
        }
        return (String) model.getValueAt(row, 0);
    }

    private void onRequest() {
        try {
            TimeSlot slot = new TimeSlot((DayOfWeek) day.getSelectedItem(), (Integer) period.getSelectedItem());
            RoomBooking b = service.request((Faculty) user, (Room) room.getSelectedItem(), slot, purpose.getText());
            purpose.setText("");
            BaseDashboard.showInfo(this, "Request " + b.getId() + " submitted, awaiting approval.");
        } catch (CampusException e) {
            BaseDashboard.showError(this, e);
        }
        reload();
    }

    private void onApprove() {
        String id = selectedId();
        if (id == null) {
            return;
        }
        try {
            service.approve(id, (Admin) user);
        } catch (CampusException e) {
            BaseDashboard.showError(this, e);
        }
        reload();
    }

    private void onReject() {
        String id = selectedId();
        if (id == null) {
            return;
        }
        String reason = JOptionPane.showInputDialog(this, "Reason for rejecting " + id + ":");
        if (reason == null) {
            return;
        }
        try {
            service.reject(id, (Admin) user, reason);
        } catch (CampusException e) {
            BaseDashboard.showError(this, e);
        }
        reload();
    }

    private void onCancel() {
        String id = selectedId();
        if (id == null) {
            return;
        }
        try {
            service.cancel(id, user);
        } catch (CampusException e) {
            BaseDashboard.showError(this, e);
        }
        reload();
    }

    /** Colours each row by booking status. */
    private static final class StatusRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focus,
                                                       int row, int col) {
            super.getTableCellRendererComponent(t, value, selected, focus, row, col);
            Object status = t.getModel().getValueAt(t.convertRowIndexToModel(row), STATUS_COLUMN);
            Color c = status == BookingStatus.PENDING ? new Color(0xFFF3CD)
                    : status == BookingStatus.APPROVED ? new Color(0xD4EDDA)
                    : status == BookingStatus.REJECTED ? new Color(0xF8D7DA) : new Color(0xE2E3E5);
            setBackground(selected ? c.darker() : c);
            return this;
        }
    }
}
