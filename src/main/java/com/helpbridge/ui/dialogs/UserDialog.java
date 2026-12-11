package com.helpbridge.ui.dialogs;

import com.helpbridge.exception.ValidationException;
import com.helpbridge.model.Organization;
import com.helpbridge.model.Role;
import com.helpbridge.model.UserAccount;
import com.helpbridge.service.UserService;

import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.Component;

/** Create or edit a user account (used by both administrator roles). */
public class UserDialog extends FormDialog {

    private final UserAccount admin;
    private final UserAccount existing;
    private final UserService users;
    private final JTextField username = new JTextField(24);
    private final JTextField fullName = new JTextField(24);
    private final JTextField email = new JTextField(24);
    private final JComboBox<Role> role = new JComboBox<>();
    private final JComboBox<Organization> organization = new JComboBox<>();
    private final JPasswordField password = new JPasswordField(24);
    private final JCheckBox active = new JCheckBox("Account can log in");

    public UserDialog(Component parent, UserAccount admin, UserAccount existing, UserService users) {
        super(parent, existing == null ? "Add user" : "Edit user",
                admin.getEnterpriseName(), existing == null ? "Create user" : "Save changes");
        this.admin = admin;
        this.existing = existing;
        this.users = users;

        users.manageableRoles(admin).forEach(role::addItem);
        role.addActionListener(e -> loadOrganizations());
        active.setOpaque(false);
        active.setSelected(true);

        if (existing != null) {
            username.setText(existing.getUsername());
            username.setEnabled(false);
            fullName.setText(existing.getFullName());
            email.setText(existing.getEmail());
            role.setSelectedItem(existing.getRole());
            active.setSelected(existing.isActive());
        }
        loadOrganizations();
        if (existing != null) {
            for (int i = 0; i < organization.getItemCount(); i++) {
                if (organization.getItemAt(i).getId() == existing.getOrganizationId()) {
                    organization.setSelectedIndex(i);
                }
            }
        }

        form.add("Username", username)
                .add("Full name", fullName)
                .add("Email", email)
                .add("Role", role)
                .add("Organization", organization)
                .add(existing == null ? "Password" : "New password", password)
                .note(existing == null ? "At least 6 characters." : "Leave empty to keep the current password.")
                .add("Status", active);
    }

    private void loadOrganizations() {
        Role r = (Role) role.getSelectedItem();
        organization.removeAllItems();
        if (r != null) {
            users.organizationsFor(admin, r).forEach(organization::addItem);
        }
    }

    @Override
    protected void save() {
        Organization org = (Organization) organization.getSelectedItem();
        if (org == null) {
            throw new ValidationException("Please choose an organization. If the list is empty, add a department or team first.");
        }
        UserAccount u = existing == null ? new UserAccount() : existing;
        UserAccount backup = copy(u);
        u.setUsername(username.getText());
        u.setFullName(fullName.getText());
        u.setEmail(email.getText());
        u.setRole((Role) role.getSelectedItem());
        u.setOrganizationId(org.getId());
        u.setActive(active.isSelected());
        u.setPlainPassword(new String(password.getPassword()));
        try {
            if (existing == null) {
                users.createUser(admin, u);
            } else {
                users.updateUser(admin, u);
            }
        } catch (RuntimeException e) {
            restore(u, backup);
            throw e;
        }
    }

    private static UserAccount copy(UserAccount u) {
        UserAccount c = new UserAccount();
        c.setFullName(u.getFullName());
        c.setEmail(u.getEmail());
        c.setRole(u.getRole());
        c.setOrganizationId(u.getOrganizationId());
        c.setActive(u.isActive());
        return c;
    }

    /** Puts back the original values if saving failed, so the table keeps showing what is in the database. */
    private static void restore(UserAccount u, UserAccount backup) {
        if (u.getId() == 0) {
            return;
        }
        u.setFullName(backup.getFullName());
        u.setEmail(backup.getEmail());
        u.setRole(backup.getRole());
        u.setOrganizationId(backup.getOrganizationId());
        u.setActive(backup.isActive());
        u.setPlainPassword(null);
    }
}
