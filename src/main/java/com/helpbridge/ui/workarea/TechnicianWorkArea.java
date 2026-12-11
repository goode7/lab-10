package com.helpbridge.ui.workarea;

import com.helpbridge.model.UserAccount;
import com.helpbridge.model.WorkRequest;
import com.helpbridge.ui.Ui;
import com.helpbridge.ui.components.Column;
import com.helpbridge.ui.components.DataTablePanel;
import com.helpbridge.ui.components.KpiCard;
import com.helpbridge.ui.components.RequestColumns;
import com.helpbridge.ui.dialogs.PartsDialog;

import java.util.List;

import static com.helpbridge.model.RequestStatus.*;

/** Normal user at the IT service provider: does the repair work. */
public class TechnicianWorkArea extends WorkArea {

    public TechnicianWorkArea(UserAccount user, Runnable onProfileChanged) {
        super(user);

        // ---- My assignments (WR3 in; WR4 and WR5 out)
        KpiCard fresh = new KpiCard("New - waiting for you", Ui.WARNING);
        KpiCard active = new KpiCard("Accepted or in progress", Ui.ACCENT);
        KpiCard completed = new KpiCard("Completed", Ui.SUCCESS);
        DataTablePanel<WorkRequest> mine = new DataTablePanel<>("My assignments",
                "Jobs from your service desk. Accept, start work, request parts and resolve.",
                () -> workflow.myAssignments(user),
                List.of(RequestColumns.id(), RequestColumns.title(), RequestColumns.category(), RequestColumns.priority(),
                        RequestColumns.status(), RequestColumns.device(),
                        new Column<WorkRequest>("Assigned by", WorkRequest::getSenderName, 120),
                        RequestColumns.updated()))
                .withFilter("All statuses", RequestColumns::statusKey)
                .withSummary(summaryRow(fresh, active, completed));
        mine.addSelectionAction("Accept", Ui.Style.PRIMARY, r -> r.getStatus() == ASSIGNED,
                r -> act(() -> workflow.acceptAssignment(user, r), null));
        mine.addSelectionAction("Decline", Ui.Style.DANGER, r -> r.getStatus() == ASSIGNED, r ->
                Ui.askText(this, "Decline assignment", "Why can't you take this job? Your manager will reassign it.", true)
                        .ifPresent(reason -> act(() -> workflow.declineAssignment(user, r, reason), "Assignment declined.")));
        mine.addSelectionAction("Start work", Ui.Style.PRIMARY, r -> r.getStatus() == ACCEPTED,
                r -> act(() -> workflow.startWork(user, r), null));
        mine.addSelectionAction("Request parts", Ui.Style.SECONDARY, r -> r.getStatus() == IN_PROGRESS, r -> {
            if (new PartsDialog(this, user, r, workflow).showDialog()) {
                refreshAll();
                Ui.info(this, "Parts approval request sent to the client's IT Department.");
            }
        });
        mine.addSelectionAction("Mark resolved", Ui.Style.PRIMARY, r -> r.getStatus() == IN_PROGRESS, r ->
                Ui.askText(this, "Mark resolved", "What did you do to fix it? The employee will be asked to confirm.", true)
                        .ifPresent(note -> act(() -> workflow.markResolved(user, r, note),
                                "Resolved. The employee has been asked to confirm the fix.")));
        mine.addSelectionAction("View details", Ui.Style.SECONDARY, r -> true, this::showDetails);
        mine.onDoubleClick(this::showDetails);
        mine.setAfterRefresh(() -> {
            List<WorkRequest> rows = mine.rows();
            fresh.setValue(rows.stream().filter(r -> r.getStatus() == ASSIGNED).count());
            active.setValue(rows.stream().filter(r -> r.getStatus() == ACCEPTED || r.getStatus() == IN_PROGRESS).count());
            completed.setValue(rows.stream().filter(r -> r.getStatus() == COMPLETED).count());
            setTabCount(mine, "My assignments", rows.stream().filter(r -> r.getStatus() == ASSIGNED).count());
        });

        // ---- My parts requests (WR4 tracking)
        DataTablePanel<WorkRequest> parts = new DataTablePanel<>("My parts requests",
                "Purchases you asked client companies to approve.",
                () -> workflow.myPartsRequests(user),
                List.of(RequestColumns.id(), RequestColumns.title(), RequestColumns.cost(), RequestColumns.status(),
                        RequestColumns.receiverEnterprise("Client"),
                        new Column<WorkRequest>("Decision note", w -> w.getResolutionNote() == null ? "" : w.getResolutionNote(), 240),
                        RequestColumns.updated()))
                .withFilter("All statuses", RequestColumns::statusKey);
        parts.addSelectionAction("View details", Ui.Style.SECONDARY, r -> true, this::showDetails);
        parts.onDoubleClick(this::showDetails);

        addTab("My assignments", mine);
        addTab("My parts requests", parts);
        addTab("My profile", new ProfilePanel(user, onProfileChanged));
        refreshAll();
    }
}
