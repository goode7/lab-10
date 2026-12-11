package com.helpbridge.ui.workarea;

import com.helpbridge.model.Asset;
import com.helpbridge.model.RequestStatus;
import com.helpbridge.model.UserAccount;
import com.helpbridge.model.WorkRequest;
import com.helpbridge.service.AssetService;
import com.helpbridge.ui.Ui;
import com.helpbridge.ui.components.Column;
import com.helpbridge.ui.components.DataTablePanel;
import com.helpbridge.ui.components.KpiCard;
import com.helpbridge.ui.components.RequestColumns;
import com.helpbridge.ui.dialogs.SupportRequestDialog;

import java.util.List;

import static com.helpbridge.model.RequestStatus.*;

/** Normal user at the client company: raises problems and confirms fixes. */
public class EmployeeWorkArea extends WorkArea {

    private final AssetService assets = new AssetService();

    public EmployeeWorkArea(UserAccount user, Runnable onProfileChanged) {
        super(user);

        // ---- My requests (WR1)
        KpiCard open = new KpiCard("Open requests", Ui.WARNING);
        KpiCard waiting = new KpiCard("Waiting for my confirmation", Ui.ACCENT);
        KpiCard done = new KpiCard("Resolved or closed", Ui.SUCCESS);
        DataTablePanel<WorkRequest> mine = new DataTablePanel<>("My support requests",
                "Problems you reported to " + user.getEnterpriseName() + " IT. Double-click a row for the full history.",
                () -> workflow.mySupportRequests(user),
                List.of(RequestColumns.id(), RequestColumns.title(), RequestColumns.category(), RequestColumns.priority(),
                        RequestColumns.status(), RequestColumns.handledBy(), RequestColumns.created(), RequestColumns.updated()))
                .withFilter("All statuses", RequestColumns::statusKey)
                .withSummary(summaryRow(open, waiting, done));
        mine.addAction("+ New request", Ui.Style.PRIMARY, () -> {
            List<Asset> myAssets = assets.myAssets(user);
            if (new SupportRequestDialog(this, user, myAssets, workflow).showDialog()) {
                refreshAll();
                Ui.info(this, "Your request was sent to the IT Department.");
            }
        });
        mine.addSelectionAction("View details", Ui.Style.SECONDARY, r -> true, this::showDetails);
        mine.addSelectionAction("Cancel request", Ui.Style.DANGER, r -> r.getStatus() == PENDING, r -> {
            if (Ui.confirm(this, "Cancel request #" + r.getId() + " \"" + r.getTitle() + "\"?")) {
                act(() -> workflow.cancelSupportRequest(user, r), null);
            }
        });
        mine.onDoubleClick(this::showDetails);

        // ---- Confirm fixes (WR5, from the provider)
        DataTablePanel<WorkRequest> confirmations = new DataTablePanel<>("Confirm fixes",
                "The technician says your problem is fixed. Confirm it, or reopen it if it still happens.",
                () -> workflow.myConfirmations(user),
                List.of(RequestColumns.id(), RequestColumns.title(),
                        new Column<WorkRequest>("Technician", r -> r.getSenderName() + " (" + r.getSenderEnterpriseName() + ")", 220),
                        RequestColumns.status(), RequestColumns.device(), RequestColumns.created()))
                .withFilter("All statuses", RequestColumns::statusKey);
        confirmations.addSelectionAction("Confirm it is fixed", Ui.Style.PRIMARY, r -> r.getStatus() == PENDING, r ->
                Ui.askText(this, "Confirm fix", "What the technician did:\n" + r.getDescription()
                        + "\n\nAny comment? (optional)", false)
                        .ifPresent(comment -> act(() -> workflow.confirmResolution(user, r, comment),
                                "Thank you! The request is now closed.")));
        confirmations.addSelectionAction("Still not fixed - reopen", Ui.Style.DANGER, r -> r.getStatus() == PENDING, r ->
                Ui.askText(this, "Reopen request", "What is still wrong?", true)
                        .ifPresent(reason -> act(() -> workflow.reopen(user, r, reason),
                                "The request was sent back to the technician.")));
        confirmations.addSelectionAction("View details", Ui.Style.SECONDARY, r -> true, this::showDetails);
        confirmations.onDoubleClick(this::showDetails);

        mine.setAfterRefresh(() -> {
            List<WorkRequest> rows = mine.rows();
            open.setValue(rows.stream().filter(r -> r.getStatus() == PENDING || r.getStatus() == ESCALATED).count());
            done.setValue(rows.stream().filter(r -> r.getStatus() == RESOLVED || r.getStatus() == CLOSED).count());
            waiting.setValue(workflow.myConfirmations(user).stream().filter(r -> r.getStatus() == PENDING).count());
        });
        confirmations.setAfterRefresh(() -> setTabCount(confirmations, "Confirm fixes",
                confirmations.rows().stream().filter(r -> r.getStatus() == RequestStatus.PENDING).count()));

        // ---- My equipment
        DataTablePanel<Asset> equipment = new DataTablePanel<>("My equipment",
                "Devices your company has assigned to you.",
                () -> assets.myAssets(user),
                List.of(new Column<Asset>("Asset tag", Asset::getAssetTag, 110),
                        new Column<Asset>("Name", Asset::getName, 260),
                        new Column<Asset>("Category", Asset::getCategory, 130),
                        new Column<Asset>("Status", Asset::getStatus, 110),
                        new Column<Asset>("Purchased", Asset::getPurchaseDate, 110)));

        addTab("My requests", mine);
        addTab("Confirm fixes", confirmations);
        addTab("My equipment", equipment);
        addTab("My profile", new ProfilePanel(user, onProfileChanged));
        refreshAll();
    }
}
