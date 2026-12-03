package com.campus.hub.gui;

import com.campus.hub.exception.AuthenticationException;
import com.campus.hub.exception.InvalidInputException;
import com.campus.hub.model.User;
import com.campus.hub.service.AuthService;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

/** Login screen with an inline error label. */
public final class LoginFrame extends JFrame {
    private static final long serialVersionUID = 1L;

    private final JTextField userField = new JTextField(16);
    private final JPasswordField passField = new JPasswordField(16);
    private final JLabel errorLabel = new JLabel(" ");
    private final transient AuthService auth;

    public LoginFrame(AuthService auth) {
        super("Smart Campus Hub - Login");
        this.auth = auth;
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JLabel title = new JLabel("Smart Campus Hub", SwingConstants.CENTER);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 22f));
        errorLabel.setForeground(new Color(0xC62828));

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 24, 8, 24));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 5, 5, 5);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridx = 0;
        c.gridy = 0;
        c.gridwidth = 2;
        form.add(title, c);
        c.gridy = 1;
        form.add(new JLabel("Sign in to continue", SwingConstants.CENTER), c);
        c.gridwidth = 1;
        c.gridy = 2;
        form.add(new JLabel("Username"), c);
        c.gridx = 1;
        form.add(userField, c);
        c.gridx = 0;
        c.gridy = 3;
        form.add(new JLabel("Password"), c);
        c.gridx = 1;
        form.add(passField, c);
        c.gridx = 0;
        c.gridy = 4;
        c.gridwidth = 2;
        form.add(errorLabel, c);
        JButton login = new JButton("Login");
        login.addActionListener(e -> onLogin());
        c.gridy = 5;
        form.add(login, c);

        JLabel hint = new JLabel("Demo: admin, faculty1-5, student1-9 / password pass123", SwingConstants.CENTER);
        hint.setForeground(Color.GRAY);
        hint.setBorder(BorderFactory.createEmptyBorder(0, 8, 12, 8));

        getContentPane().add(form, BorderLayout.CENTER);
        getContentPane().add(hint, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(login);
        pack();
        setLocationRelativeTo(null);
    }

    private void onLogin() {
        try {
            User user = auth.login(userField.getText(), new String(passField.getPassword()));
            MainFrame main = new MainFrame(auth);
            main.showDashboard(user);
            dispose();
        } catch (InvalidInputException e) {
            showError("All fields are required (" + e.getMessage() + ")");
        } catch (AuthenticationException e) {
            showError(e.getMessage());
            passField.setText("");
            JOptionPane.showMessageDialog(this, e.getMessage(), "Login failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showError(String message) {
        errorLabel.setText(message);
    }
}
