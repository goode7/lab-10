package com.helpbridge.ui.dialogs;

import com.helpbridge.model.UserAccount;
import com.helpbridge.model.WorkRequest;
import com.helpbridge.service.WorkflowService;
import com.helpbridge.service.WorkflowService.TechnicianLoad;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import java.awt.Component;
import java.util.Comparator;
import java.util.List;

/** WR3: the service desk manager picks a technician for a service request. */
public class AssignDialog extends FormDialog {

    private final UserAccount manager;
    private final WorkRequest request;
    private final WorkflowService workflow;
    private final JComboBox<TechnicianLoad> technician = new JComboBox<>();

    public AssignDialog(Component parent, UserAccount manager, WorkRequest request,
                        List<TechnicianLoad> workload, WorkflowService workflow) {
        super(parent, "Assign a technician", "#" + request.getId() + "  " + request.getTitle(), "Assign");
        this.manager = manager;
        this.request = request;
        this.workflow = workflow;
        workload.stream()
                .sorted(Comparator.comparingInt(TechnicianLoad::activeAssignments))
                .forEach(technician::addItem);
        form.add("Client", new JLabel(request.getSenderEnterpriseName()))
                .add("Priority", new JLabel(request.getPriority().label()))
                .add("Technician", technician)
                .note("Technicians are listed with the fewest active assignments first.");
    }

    @Override
    protected void save() {
        TechnicianLoad choice = (TechnicianLoad) technician.getSelectedItem();
        workflow.assignTechnician(manager, request, choice == null ? null : choice.technician());
    }
}
