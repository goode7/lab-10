package com.helpbridge.ui.dialogs;

import com.helpbridge.model.Organization;
import com.helpbridge.model.Priority;
import com.helpbridge.model.UserAccount;
import com.helpbridge.model.WorkRequest;
import com.helpbridge.service.WorkflowService;
import com.helpbridge.ui.Ui;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.Component;
import java.awt.Dimension;
import java.util.List;

/** WR2: the client IT administrator sends a support request to an IT service provider. */
public class EscalateDialog extends FormDialog {

    private final UserAccount admin;
    private final WorkRequest request;
    private final WorkflowService workflow;
    private final JComboBox<Organization> desk = new JComboBox<>();
    private final JComboBox<Priority> priority = new JComboBox<>(Priority.values());
    private final JTextArea notes = Ui.textArea(4);

    public EscalateDialog(Component parent, UserAccount admin, WorkRequest request,
                          List<Organization> serviceDesks, WorkflowService workflow) {
        super(parent, "Escalate to a service provider",
                "#" + request.getId() + "  " + request.getTitle(), "Escalate");
        this.admin = admin;
        this.request = request;
        this.workflow = workflow;
        serviceDesks.forEach(desk::addItem);
        desk.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focus) {
                JLabel l = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focus);
                if (value instanceof Organization o) {
                    l.setText(o.getFullName());
                }
                return l;
            }
        });
        priority.setSelectedItem(request.getPriority());
        JScrollPane sp = Ui.scroll(notes);
        sp.setPreferredSize(new Dimension(380, 100));
        form.add("Service provider", desk)
                .add("Priority", priority)
                .add("Notes for the provider", sp)
                .note("Optional: what you have already checked, access details, deadlines.");
    }

    @Override
    protected void save() {
        workflow.escalate(admin, request, (Organization) desk.getSelectedItem(),
                (Priority) priority.getSelectedItem(), notes.getText());
    }
}
