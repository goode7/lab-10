package com.helpbridge.ui.workarea;

import com.helpbridge.model.Asset;
import com.helpbridge.model.Organization;
import com.helpbridge.model.Priority;
import com.helpbridge.model.RequestCategory;
import com.helpbridge.model.RequestStatus;
import com.helpbridge.model.Role;
import com.helpbridge.model.UserAccount;
import com.helpbridge.model.WorkRequest;
import com.helpbridge.service.AssetService;
import com.helpbridge.service.OrganizationService;
import com.helpbridge.service.ReportService;
import com.helpbridge.service.UserService;
import com.helpbridge.ui.Ui;
import com.helpbridge.ui.components.BarChart;
import com.helpbridge.ui.components.Column;
import com.helpbridge.ui.components.DashboardPanel;
import com.helpbridge.ui.components.DataTablePanel;
import com.helpbridge.ui.components.KpiCard;
import com.helpbridge.ui.components.RequestColumns;
import com.helpbridge.ui.dialogs.AssetDialog;
import com.helpbridge.ui.dialogs.EscalateDialog;
import com.helpbridge.ui.dialogs.UserDialog;

import java.util.Arrays;
import java.util.List;

import static com.helpbridge.model.RequestStatus.*;

/** Administrator at the client company: triages requests, escalates to the provider, approves costs, manages data. */
public class ClientAdminWorkArea extends WorkArea {

    private final OrganizationService orgService = new OrganizationService();
    private final UserService userService = new UserService();
    private final AssetService assetService = new AssetService();

    public ClientAdminWorkArea(UserAccount user, Runnable onProfileChanged) {
        super(user);

        // ---- Dashboard
        DashboardPanel dashboard = new DashboardPanel("IT Department overview",
                user.getEnterpriseName() + " · live figures from the database");
        KpiCard pending = dashboard.kpi("New requests to triage", Ui.WARNING);
        KpiCard withProvider = dashboard.kpi("Escalated to providers", new java.awt.Color(0x6A1B9A));
        KpiCard parts = dashboard.kpi("Parts awaiting approval", Ui.ACCENT);
        KpiCard closed = dashboard.kpi("Resolved or closed", Ui.SUCCESS);
        KpiCard avg = dashboard.kpi("Average hours to resolve", Ui.MUTED);
        BarChart byStatus = dashboard.chart("Support requests by status");
        BarChart byCategory = dashboard.chart("Support requests by category");
        BarChart byPriority = dashboard.chart("Support requests by priority");
        BarChart providerStatus = dashboard.chart("Escalated service requests by status");
        dashboard.onRefresh(() -> {
            List<WorkRequest> queue = workflow.supportQueue(user);
            List<WorkRequest> escalated = workflow.escalatedByMyOrg(user);
            List<WorkRequest> partsList = workflow.partsApprovalsForMyOrg(user);
            pending.setValue(ReportService.count(queue, r -> r.getStatus() == PENDING));
            withProvider.setValue(ReportService.count(queue, r -> r.getStatus() == ESCALATED));
            parts.setValue(ReportService.count(partsList, r -> r.getStatus() == PENDING));
            closed.setValue(ReportService.count(queue, r -> r.getStatus() == RESOLVED || r.getStatus() == CLOSED));
            avg.setValue(ReportService.averageResolutionHours(queue).stream()
                    .mapToObj(h -> String.format("%.1f", h)).findFirst().orElse("—"));
            List<RequestStatus> statuses = Arrays.asList(RequestStatus.values());
            byStatus.setData(ReportService.countBy(queue, WorkRequest::getStatus, statuses), WorkArea::statusColor);
            byCategory.setData(ReportService.countBy(queue, WorkRequest::getCategory, Arrays.asList(RequestCategory.values())), null);
            byPriority.setData(ReportService.countBy(queue, WorkRequest::getPriority, Arrays.asList(Priority.values())), WorkArea::priorityColor);
            providerStatus.setData(ReportService.countBy(escalated, WorkRequest::getStatus, statuses), WorkArea::statusColor);
        });

        // ---- Support queue (WR1 in, WR2 out)
        DataTablePanel<WorkRequest> queue = new DataTablePanel<>("Support queue",
                "Requests from employees. Solve them yourself, or escalate to an IT service provider.",
                () -> workflow.supportQueue(user),
                List.of(RequestColumns.id(), RequestColumns.title(), RequestColumns.category(), RequestColumns.priority(),
                        RequestColumns.status(), RequestColumns.from(), RequestColumns.handledBy(), RequestColumns.updated()))
                .withFilter("All statuses", RequestColumns::statusKey);
        queue.addSelectionAction("Escalate to provider", Ui.Style.PRIMARY, r -> r.getStatus() == PENDING, r -> {
            List<Organization> desks = orgService.serviceDesks();
            if (desks.isEmpty()) {
                Ui.warn(this, "No IT service provider is registered in the ecosystem yet.");
                return;
            }
            if (new EscalateDialog(this, user, r, desks, workflow).showDialog()) {
                refreshAll();
                Ui.info(this, "Request #" + r.getId() + " was escalated. The provider's service desk can see it now.");
            }
        });
        queue.addSelectionAction("Resolve internally", Ui.Style.SECONDARY, r -> r.getStatus() == PENDING, r ->
                Ui.askText(this, "Resolve internally", "How did you fix it? The employee will see this note.", true)
                        .ifPresent(note -> act(() -> workflow.resolveInternally(user, r, note), "Request marked as resolved.")));
        queue.addSelectionAction("Reject", Ui.Style.DANGER, r -> r.getStatus() == PENDING, r ->
                Ui.askText(this, "Reject request", "Why is this request rejected? The employee will see this reason.", true)
                        .ifPresent(reason -> act(() -> workflow.rejectSupportRequest(user, r, reason), "Request rejected.")));
        queue.addSelectionAction("View details", Ui.Style.SECONDARY, r -> true, this::showDetails);
        queue.onDoubleClick(this::showDetails);
        queue.setAfterRefresh(() -> setTabCount(queue, "Support queue",
                queue.rows().stream().filter(r -> r.getStatus() == PENDING).count()));

        // ---- Escalated (WR2 tracking)
        DataTablePanel<WorkRequest> escalated = new DataTablePanel<>("Escalated to providers",
                "Service requests your department sent to an IT service provider.",
                () -> workflow.escalatedByMyOrg(user),
                List.of(RequestColumns.id(), RequestColumns.title(), RequestColumns.priority(), RequestColumns.status(),
                        RequestColumns.receiverEnterprise("Provider"), RequestColumns.handledBy(),
                        RequestColumns.created(), RequestColumns.updated()))
                .withFilter("All statuses", RequestColumns::statusKey);
        escalated.addSelectionAction("View details", Ui.Style.SECONDARY, r -> true, this::showDetails);
        escalated.onDoubleClick(this::showDetails);

        // ---- Parts approvals (WR4 in)
        DataTablePanel<WorkRequest> partsTable = new DataTablePanel<>("Parts approvals",
                "Technicians from the provider need your approval before buying parts.",
                () -> workflow.partsApprovalsForMyOrg(user),
                List.of(RequestColumns.id(), RequestColumns.title(), RequestColumns.cost(), RequestColumns.status(),
                        new Column<WorkRequest>("Requested by", r -> r.getSenderName() + " (" + r.getSenderEnterpriseName() + ")", 220),
                        RequestColumns.device(), RequestColumns.created()))
                .withFilter("All statuses", RequestColumns::statusKey);
        partsTable.addSelectionAction("Approve", Ui.Style.PRIMARY, r -> r.getStatus() == PENDING, r ->
                Ui.askText(this, "Approve parts", "Approve " + Ui.money(r.getEstimatedCost()) + " for \""
                        + r.getTitle() + "\"?\n\nOptional note:", false)
                        .ifPresent(note -> act(() -> workflow.decidePartsApproval(user, r, true, note), "Parts approved.")));
        partsTable.addSelectionAction("Deny", Ui.Style.DANGER, r -> r.getStatus() == PENDING, r ->
                Ui.askText(this, "Deny parts", "Why are you denying this purchase?", true)
                        .ifPresent(note -> act(() -> workflow.decidePartsApproval(user, r, false, note), "Parts request denied.")));
        partsTable.addSelectionAction("View details", Ui.Style.SECONDARY, r -> true, this::showDetails);
        partsTable.onDoubleClick(this::showDetails);
        partsTable.setAfterRefresh(() -> setTabCount(partsTable, "Parts approvals",
                partsTable.rows().stream().filter(r -> r.getStatus() == PENDING).count()));

        // ---- Assets (CRUD)
        DataTablePanel<Asset> assets = new DataTablePanel<>("IT assets",
                "Company devices. Create, edit and delete records here.",
                () -> assetService.listForEnterprise(user.getEnterpriseId()),
                List.of(new Column<Asset>("Asset tag", Asset::getAssetTag, 110),
                        new Column<Asset>("Name", Asset::getName, 240),
                        new Column<Asset>("Category", Asset::getCategory, 120),
                        new Column<Asset>("Status", Asset::getStatus, 110),
                        new Column<Asset>("Assigned to", Asset::getAssignedToName, 160),
                        new Column<Asset>("Purchased", Asset::getPurchaseDate, 110)))
                .withFilter("All statuses", a -> a.getStatus().label());
        assets.addAction("+ Add asset", Ui.Style.PRIMARY, () -> {
            if (new AssetDialog(this, user, null, employees(), assetService).showDialog()) {
                refreshAll();
            }
        });
        assets.addSelectionAction("Edit", Ui.Style.SECONDARY, a -> true, a -> {
            if (new AssetDialog(this, user, a, employees(), assetService).showDialog()) {
                refreshAll();
            }
        });
        assets.addSelectionAction("Delete", Ui.Style.DANGER, a -> true, a -> {
            if (Ui.confirm(this, "Delete asset " + a.getAssetTag() + " (" + a.getName() + ")?\n"
                    + "Work requests that mention it will keep their history.")) {
                act(() -> assetService.delete(user, a), "Asset deleted.");
            }
        });

        // ---- Users (CRUD)
        DataTablePanel<UserAccount> users = UserTables.create(this, user, userService,
                "Users", "Employees and IT administrators of " + user.getEnterpriseName());

        // ---- Departments (CRUD)
        DataTablePanel<Organization> departments = OrganizationTables.create(this, user, orgService,
                "Departments", "Business departments whose employees can raise support requests.");

        addTab("Dashboard", dashboard);
        addTab("Support queue", queue);
        addTab("Escalated to providers", escalated);
        addTab("Parts approvals", partsTable);
        addTab("Assets", assets);
        addTab("Users", users);
        addTab("Departments", departments);
        addTab("My profile", new ProfilePanel(user, onProfileChanged));
        refreshAll();
    }

    private List<UserAccount> employees() {
        return userService.findByRole(user, Role.EMPLOYEE);
    }
}
