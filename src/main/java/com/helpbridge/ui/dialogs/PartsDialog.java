package com.helpbridge.ui.dialogs;

import com.helpbridge.exception.ValidationException;
import com.helpbridge.model.UserAccount;
import com.helpbridge.model.WorkRequest;
import com.helpbridge.service.WorkflowService;
import com.helpbridge.ui.Ui;

import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.Component;
import java.awt.Dimension;
import java.math.BigDecimal;

/** WR4: a technician asks the client company to approve the cost of a part. */
public class PartsDialog extends FormDialog {

    private final UserAccount technician;
    private final WorkRequest assignment;
    private final WorkflowService workflow;
    private final JTextField item = new JTextField(28);
    private final JTextField cost = new JTextField(10);
    private final JTextArea justification = Ui.textArea(4);

    public PartsDialog(Component parent, UserAccount technician, WorkRequest assignment, WorkflowService workflow) {
        super(parent, "Request parts approval",
                "The client's IT Department must approve the cost before you buy the part.", "Send request");
        this.technician = technician;
        this.assignment = assignment;
        this.workflow = workflow;
        JScrollPane sp = Ui.scroll(justification);
        sp.setPreferredSize(new Dimension(380, 100));
        form.add("Part or item", item)
                .add("Estimated cost ($)", cost)
                .note("Numbers only, e.g. 129.99")
                .add("Justification", sp);
    }

    @Override
    protected void save() {
        BigDecimal amount;
        try {
            amount = new BigDecimal(cost.getText().trim().replace("$", "").replace(",", ""));
        } catch (NumberFormatException e) {
            throw new ValidationException("Please enter the estimated cost as a number, for example 129.99.");
        }
        workflow.requestPartsApproval(technician, assignment, item.getText(), justification.getText(), amount);
    }
}
