package com.helpbridge.ui.dialogs;

import com.helpbridge.exception.ValidationException;
import com.helpbridge.model.Asset;
import com.helpbridge.model.AssetCategory;
import com.helpbridge.model.AssetStatus;
import com.helpbridge.model.UserAccount;
import com.helpbridge.service.AssetService;
import com.helpbridge.ui.components.Choice;

import javax.swing.JComboBox;
import javax.swing.JTextField;
import java.awt.Component;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

/** Create or edit an IT asset. */
public class AssetDialog extends FormDialog {

    private final UserAccount admin;
    private final Asset existing;
    private final AssetService assets;
    private final JTextField tag = new JTextField(20);
    private final JTextField name = new JTextField(24);
    private final JComboBox<AssetCategory> category = new JComboBox<>(AssetCategory.values());
    private final JComboBox<AssetStatus> status = new JComboBox<>(AssetStatus.values());
    private final JComboBox<Choice<UserAccount>> assignedTo = new JComboBox<>();
    private final JTextField purchaseDate = new JTextField(12);

    public AssetDialog(Component parent, UserAccount admin, Asset existing, List<UserAccount> people, AssetService assets) {
        super(parent, existing == null ? "Add asset" : "Edit asset", admin.getEnterpriseName(),
                existing == null ? "Add asset" : "Save changes");
        this.admin = admin;
        this.existing = existing;
        this.assets = assets;
        assignedTo.addItem(new Choice<>("— Not assigned —", null));
        people.stream().filter(UserAccount::isActive)
                .forEach(p -> assignedTo.addItem(new Choice<>(p.getFullName() + " (" + p.getOrganizationName() + ")", p)));
        status.setSelectedItem(AssetStatus.IN_USE);
        if (existing != null) {
            tag.setText(existing.getAssetTag());
            name.setText(existing.getName());
            category.setSelectedItem(existing.getCategory());
            status.setSelectedItem(existing.getStatus());
            purchaseDate.setText(existing.getPurchaseDate() == null ? "" : existing.getPurchaseDate().toString());
            for (int i = 0; i < assignedTo.getItemCount(); i++) {
                UserAccount p = assignedTo.getItemAt(i).value();
                if (p != null && existing.getAssignedToId() != null && p.getId() == existing.getAssignedToId()) {
                    assignedTo.setSelectedIndex(i);
                }
            }
        }
        form.add("Asset tag", tag).note("Unique, e.g. NW-LT-010")
                .add("Name", name)
                .add("Category", category)
                .add("Status", status)
                .add("Assigned to", assignedTo)
                .add("Purchase date", purchaseDate).note("Optional, format YYYY-MM-DD");
    }

    @Override
    protected void save() {
        LocalDate date = null;
        if (!purchaseDate.getText().isBlank()) {
            try {
                date = LocalDate.parse(purchaseDate.getText().trim());
            } catch (DateTimeParseException e) {
                throw new ValidationException("Please enter the purchase date as YYYY-MM-DD, for example 2024-03-15.");
            }
        }
        Asset a = new Asset();
        a.setId(existing == null ? 0 : existing.getId());
        a.setAssetTag(tag.getText());
        a.setName(name.getText());
        a.setCategory((AssetCategory) category.getSelectedItem());
        a.setStatus((AssetStatus) status.getSelectedItem());
        Choice<UserAccount> who = assignedTo.getItemAt(assignedTo.getSelectedIndex());
        a.setAssignedToId(who == null || who.value() == null ? null : who.value().getId());
        a.setPurchaseDate(date);
        assets.save(admin, a);
    }
}
