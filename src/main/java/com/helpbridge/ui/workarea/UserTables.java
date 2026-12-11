package com.helpbridge.ui.workarea;

import com.helpbridge.model.UserAccount;
import com.helpbridge.service.UserService;
import com.helpbridge.ui.Ui;
import com.helpbridge.ui.components.Column;
import com.helpbridge.ui.components.DataTablePanel;
import com.helpbridge.ui.dialogs.UserDialog;

import java.util.List;

/** The user-management table shared by both administrator roles (Create, Read, Update, Delete). */
final class UserTables {

    private UserTables() {
    }

    static DataTablePanel<UserAccount> create(WorkArea area, UserAccount admin, UserService service,
                                              String title, String subtitle) {
        DataTablePanel<UserAccount> table = new DataTablePanel<>(title, subtitle,
                () -> service.listManagedUsers(admin),
                List.of(new Column<UserAccount>("Username", UserAccount::getUsername, 120),
                        new Column<UserAccount>("Full name", UserAccount::getFullName, 160),
                        new Column<UserAccount>("Email", UserAccount::getEmail, 230),
                        new Column<UserAccount>("Role", UserAccount::getRole, 170),
                        new Column<UserAccount>("Organization", UserAccount::getOrganizationName, 150),
                        new Column<UserAccount>("Active", UserAccount::isActive, 70)))
                .withFilter("All roles", u -> u.getRole().label());
        table.addAction("+ Add user", Ui.Style.PRIMARY, () -> {
            if (new UserDialog(area, admin, null, service).showDialog()) {
                area.refreshAll();
                Ui.info(area, "User created. They can log in now.");
            }
        });
        table.addSelectionAction("Edit", Ui.Style.SECONDARY, u -> true, u -> {
            if (new UserDialog(area, admin, u, service).showDialog()) {
                area.refreshAll();
            }
        });
        table.addSelectionAction("Delete", Ui.Style.DANGER, u -> u.getId() != admin.getId(), u -> {
            if (Ui.confirm(area, "Delete the account of " + u.getFullName() + " (" + u.getUsername() + ")?")) {
                area.act(() -> service.deleteUser(admin, u), "User deleted.");
            }
        });
        return table;
    }
}
