package com.helpbridge.ui.workarea;

import com.helpbridge.model.OrgType;
import com.helpbridge.model.Organization;
import com.helpbridge.model.UserAccount;
import com.helpbridge.service.OrganizationService;
import com.helpbridge.ui.Ui;
import com.helpbridge.ui.components.Column;
import com.helpbridge.ui.components.DataTablePanel;

import javax.swing.JOptionPane;
import java.util.List;

/** Department / team management shared by both administrator roles (Create, Read, Update, Delete). */
final class OrganizationTables {

    private OrganizationTables() {
    }

    static DataTablePanel<Organization> create(WorkArea area, UserAccount admin, OrganizationService service,
                                               String title, String subtitle) {
        OrgType editable = service.manageableType(admin);
        DataTablePanel<Organization> table = new DataTablePanel<>(title, subtitle,
                () -> service.listForEnterprise(admin.getEnterpriseId()),
                List.of(new Column<Organization>("Name", Organization::getName, 240),
                        new Column<Organization>("Type", Organization::getType, 200),
                        new Column<Organization>("Members", Organization::getMemberCount, 90)));
        table.addAction("+ Add " + editable.label().toLowerCase(), Ui.Style.PRIMARY, () -> {
            String name = ask(area, "New " + editable.label().toLowerCase(), "Name:", "");
            if (name != null) {
                Organization o = new Organization();
                o.setName(name);
                area.act(() -> service.save(admin, o), "\"" + name.trim() + "\" was added.");
            }
        });
        table.addSelectionAction("Rename", Ui.Style.SECONDARY, o -> o.getType() == editable, o -> {
            String name = ask(area, "Rename", "New name for \"" + o.getName() + "\":", o.getName());
            if (name != null) {
                String old = o.getName();
                o.setName(name);
                if (!Ui.attempt(area, () -> service.save(admin, o))) {
                    o.setName(old);
                } else {
                    area.refreshAll();
                }
            }
        });
        table.addSelectionAction("Delete", Ui.Style.DANGER, o -> o.getType() == editable, o -> {
            if (Ui.confirm(area, "Delete \"" + o.getName() + "\"?")) {
                area.act(() -> service.delete(admin, o), "Deleted.");
            }
        });
        return table;
    }

    private static String ask(WorkArea area, String title, String prompt, String initial) {
        Object value = JOptionPane.showInputDialog(area, prompt, title, JOptionPane.PLAIN_MESSAGE, null, null, initial);
        return value == null ? null : value.toString();
    }
}
