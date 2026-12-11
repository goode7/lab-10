package com.helpbridge.ui.workarea;

import com.helpbridge.model.UserAccount;
import com.helpbridge.service.AuthService;
import com.helpbridge.service.UserService;
import com.helpbridge.ui.Ui;
import com.helpbridge.ui.components.Form;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;

/** Every role can update their own name, email and password. */
public class ProfilePanel extends JPanel {

    public ProfilePanel(UserAccount user, Runnable onProfileChanged) {
        super(new BorderLayout());
        setBackground(Ui.BG);
        setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JTextField name = new JTextField(user.getFullName(), 24);
        JTextField email = new JTextField(user.getEmail(), 24);
        Form profile = new Form();
        profile.add("Username", new JLabel(user.getUsername()))
                .add("Role", new JLabel(user.getRole().label()))
                .add("Organization", new JLabel(user.getOrganizationName() + " · " + user.getEnterpriseName()))
                .add("Full name", name)
                .add("Email", email);
        JButton saveProfile = Ui.primary("Save profile");
        saveProfile.addActionListener(e -> {
            if (Ui.attempt(this, () -> new UserService().updateProfile(user, name.getText(), email.getText()))) {
                onProfileChanged.run();
                Ui.info(this, "Your profile has been updated.");
            }
        });

        JPasswordField current = new JPasswordField(24);
        JPasswordField next = new JPasswordField(24);
        JPasswordField confirm = new JPasswordField(24);
        Form password = new Form();
        password.add("Current password", current)
                .add("New password", next)
                .note("At least 6 characters.")
                .add("Confirm new password", confirm);
        JButton savePassword = Ui.primary("Change password");
        savePassword.addActionListener(e -> {
            if (Ui.attempt(this, () -> new AuthService().changePassword(user, new String(current.getPassword()),
                    new String(next.getPassword()), new String(confirm.getPassword())))) {
                current.setText("");
                next.setText("");
                confirm.setText("");
                Ui.info(this, "Your password has been changed.");
            }
        });

        JPanel cards = new JPanel(new GridLayout(1, 2, 16, 0));
        cards.setOpaque(false);
        cards.add(section("My profile", profile, saveProfile));
        cards.add(section("Change password", password, savePassword));
        add(cards, BorderLayout.NORTH);
    }

    private static JPanel section(String title, Form form, JButton button) {
        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setBackground(Ui.SURFACE);
        p.setBorder(Ui.cardBorder());
        p.add(Ui.title(title), BorderLayout.NORTH);
        p.add(form.panel(), BorderLayout.CENTER);
        JPanel b = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        b.setOpaque(false);
        b.add(button);
        p.add(b, BorderLayout.SOUTH);
        return p;
    }
}
