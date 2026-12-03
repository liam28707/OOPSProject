package com.campus.hub;

import com.campus.hub.event.EventPublisher;
import com.campus.hub.event.NotificationInbox;
import com.campus.hub.exception.DataStorageException;
import com.campus.hub.gui.LoginFrame;
import com.campus.hub.model.User;
import com.campus.hub.service.AuditService;
import com.campus.hub.service.AuthService;
import com.campus.hub.storage.DataStore;
import java.nio.file.Path;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Entry point: opens the data store and shows the login screen on the Event Dispatch Thread. */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Main::start);
    }

    private static void start() {
        try {
            UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException e) {
            System.err.println("Nimbus not available, using the default look and feel");
        }
        try {
            DataStore store = DataStore.initialize(Path.of("data"));
            EventPublisher publisher = EventPublisher.getInstance();
            publisher.subscribe(AuditService.getInstance());
            for (User u : store.users().findAll()) {
                NotificationInbox.forUser(u, publisher); // inboxes collect events for the whole run
            }
            new LoginFrame(new AuthService(store)).setVisible(true);
        } catch (DataStorageException e) {
            JOptionPane.showMessageDialog(null, "Could not open the data folder:\n" + e.getMessage(),
                    "Smart Campus Hub", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
    }
}
