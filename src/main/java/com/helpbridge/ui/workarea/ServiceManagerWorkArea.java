package com.helpbridge.ui.workarea;

import com.helpbridge.model.Priority;
import com.helpbridge.model.RequestStatus;
import com.helpbridge.model.UserAccount;
import com.helpbridge.model.WorkRequest;
import com.helpbridge.service.OrganizationService;
import com.helpbridge.service.ReportService;
import com.helpbridge.service.UserService;
import com.helpbridge.service.WorkflowService;
import com.helpbridge.ui.Ui;
import com.helpbridge.ui.components.BarChart;
import com.helpbridge.ui.components.Column;
import com.helpbridge.ui.components.DashboardPanel;
import com.helpbridge.ui.components.DataTablePanel;
import com.helpbridge.ui.components.KpiCard;
import com.helpbridge.ui.components.RequestColumns;
import com.helpbridge.ui.dialogs.AssignDialog;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import static com.helpbridge.model.RequestStatus.*;

/** Administrator at the IT service provider: receives client requests and dispatches technicians. */
public class ServiceManagerWorkArea extends WorkArea {

    private final UserService userService = new UserService();
    private final OrganizationService orgService = new OrganizationService();

    public ServiceManagerWorkArea(UserAccount user, Runnable onProfileChanged) {
        super(user);

        // ---- Dashboard
        DashboardPanel dashboard = new DashboardPanel("Service desk overview",
                user.getEnterpriseName() + " · requests from all client companies");
        KpiCard unassigned = dashboard.kpi("Waiting for a technician", Ui.WARNING);
        KpiCard working = dashboard.kpi("Being worked on", Ui.ACCENT);
        KpiCard awaiting = dashboard.kpi("Waiting for client confirmation", new java.awt.Color(0x6A1B9A));
        KpiCard closed = dashboard.kpi("Closed", Ui.SUCCESS);
        KpiCard avg = dashboard.kpi("Average hours to close", Ui.MUTED);
        BarChart byStatus = dashboard.chart("Service requests by status");
        BarChart workload = dashboard.chart("Active assignments per technician");
        BarChart byPriority = dashboard.chart("Service requests by priority");
        BarChart byClient = dashboard.chart("Service requests by client company");
        dashboard.onRefresh(() -> {
            List<WorkRequest> incoming = workflow.incomingServiceRequests(user);
            unassigned.setValue(ReportService.count(incoming, r -> r.getStatus() == OPEN));
            working.setValue(ReportService.count(incoming, r -> r.getStatus() == ASSIGNED || r.getStatus() == IN_PROGRESS));
            awaiting.setValue(ReportService.count(incoming, r -> r.getStatus() == RESOLVED));
            closed.setValue(ReportService.count(incoming, r -> r.getStatus() == CLOSED));
            avg.setValue(ReportService.averageResolutionHours(incoming).stream()
                    .mapToObj(h -> String.format("%.1f", h)).findFirst().orElse("—"));
            byStatus.setData(ReportService.countBy(incoming, WorkRequest::getStatus,
                    Arrays.asList(RequestStatus.values())), WorkArea::statusColor);
            Map<String, Integer> load = new LinkedHashMap<>();
            workflow.technicianWorkload(user).forEach(t -> load.put(t.technician().getFullName(), t.activeAssignments()));
            workload.setData(load, k -> Ui.ACCENT);
            byPriority.setData(ReportService.countBy(incoming, WorkRequest::getPriority,
                    Arrays.asList(Priority.values())), WorkArea::priorityColor);
            Map<String, Integer> clients = incoming.stream().collect(Collectors.groupingBy(
                    WorkRequest::getSenderEnterpriseName, TreeMap::new, Collectors.summingInt(r -> 1)));
            byClient.setData(clients, k -> new java.awt.Color(0x00897B));
        });

        // ---- Incoming service requests (WR2 in, WR3 out)
        DataTablePanel<WorkRequest> incoming = new DataTablePanel<>("Incoming service requests",
                "Requests escalated by client companies. Assign a technician or return the request.",
                () -> workflow.incomingServiceRequests(user),
                List.of(RequestColumns.id(), RequestColumns.title(), RequestColumns.senderEnterprise("Client"),
                        RequestColumns.category(), RequestColumns.priority(), RequestColumns.status(),
                        RequestColumns.created(), RequestColumns.updated()))
                .withFilter("All statuses", RequestColumns::statusKey);
        incoming.addSelectionAction("Assign technician", Ui.Style.PRIMARY, r -> r.getStatus() == OPEN, r -> {
            List<WorkflowService.TechnicianLoad> techs = workflow.technicianWorkload(user);
            if (techs.isEmpty()) {
                Ui.warn(this, "There are no active technicians. Add one on the Technicians tab first.");
                return;
            }
            if (new AssignDialog(this, user, r, techs, workflow).showDialog()) {
                refreshAll();
                Ui.info(this, "Request #" + r.getId() + " was assigned.");
            }
        });
        incoming.addSelectionAction("Return to client", Ui.Style.DANGER, r -> r.getStatus() == OPEN, r ->
                Ui.askText(this, "Return to client", "Why can't your team take this request? The client will see the reason.", true)
                        .ifPresent(reason -> act(() -> workflow.rejectServiceRequest(user, r, reason),
                                "The request was returned to the client's IT Department.")));
        incoming.addSelectionAction("View details", Ui.Style.SECONDARY, r -> true, this::showDetails);
        incoming.onDoubleClick(this::showDetails);
        incoming.setAfterRefresh(() -> setTabCount(incoming, "Incoming requests",
                incoming.rows().stream().filter(r -> r.getStatus() == OPEN).count()));

        // ---- Assignments (WR3 tracking)
        DataTablePanel<WorkRequest> assignments = new DataTablePanel<>("Technician assignments",
                "Every job your service desk has given to a technician.",
                () -> workflow.assignmentsByMyDesk(user),
                List.of(RequestColumns.id(), RequestColumns.title(),
                        new Column<WorkRequest>("Technician", WorkRequest::getReceiverName, 150),
                        RequestColumns.priority(), RequestColumns.status(), RequestColumns.device(), RequestColumns.updated()))
                .withFilter("All statuses", RequestColumns::statusKey);
        assignments.addSelectionAction("View details", Ui.Style.SECONDARY, r -> true, this::showDetails);
        assignments.onDoubleClick(this::showDetails);

        // ---- Technicians (CRUD) and teams (CRUD)
        var technicians = UserTables.create(this, user, userService, "Technicians and managers",
                "Staff of " + user.getEnterpriseName());
        var teams = OrganizationTables.create(this, user, orgService, "Teams",
                "Field support teams that technicians belong to.");

        addTab("Dashboard", dashboard);
        addTab("Incoming requests", incoming);
        addTab("Assignments", assignments);
        addTab("Technicians", technicians);
        addTab("Teams", teams);
        addTab("My profile", new ProfilePanel(user, onProfileChanged));
        refreshAll();
    }
}
