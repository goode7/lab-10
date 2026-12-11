package com.helpbridge.ui.dialogs;

import com.helpbridge.model.Asset;
import com.helpbridge.model.Priority;
import com.helpbridge.model.RequestCategory;
import com.helpbridge.model.UserAccount;
import com.helpbridge.service.WorkflowService;
import com.helpbridge.ui.Ui;
import com.helpbridge.ui.components.Choice;

import javax.swing.JComboBox;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.Component;
import java.awt.Dimension;
import java.util.List;

/** WR1: an employee describes a problem for their IT department. */
public class SupportRequestDialog extends FormDialog {

    private final UserAccount employee;
    private final WorkflowService workflow;
    private final JTextField title = new JTextField(30);
    private final JComboBox<RequestCategory> category = new JComboBox<>(RequestCategory.values());
    private final JComboBox<Priority> priority = new JComboBox<>(Priority.values());
    private final JComboBox<Choice<Asset>> asset = new JComboBox<>();
    private final JTextArea description = Ui.textArea(6);

    public SupportRequestDialog(Component parent, UserAccount employee, List<Asset> myAssets, WorkflowService workflow) {
        super(parent, "New support request", "Your request goes to your company's IT Department.", "Submit request");
        this.employee = employee;
        this.workflow = workflow;
        priority.setSelectedItem(Priority.MEDIUM);
        asset.addItem(new Choice<>("— Not about a specific device —", null));
        myAssets.forEach(a -> asset.addItem(new Choice<>(a.toString(), a)));
        JScrollPane sp = Ui.scroll(description);
        sp.setPreferredSize(new Dimension(380, 130));
        form.add("Title", title)
                .note("A short summary, e.g. \"Laptop will not charge\"")
                .add("Category", category)
                .add("Priority", priority)
                .add("Device", asset)
                .add("Description", sp)
                .note("What happens, since when, and what you have already tried.");
    }

    @Override
    protected void save() {
        Choice<Asset> choice = asset.getItemAt(asset.getSelectedIndex());
        Integer assetId = choice == null || choice.value() == null ? null : choice.value().getId();
        workflow.submitSupportRequest(employee, title.getText(), description.getText(),
                (RequestCategory) category.getSelectedItem(), (Priority) priority.getSelectedItem(), assetId);
    }
}
