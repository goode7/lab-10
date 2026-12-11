package com.helpbridge.service;

import com.helpbridge.config.Database;
import com.helpbridge.dao.HistoryDao;
import com.helpbridge.dao.OrganizationDao;
import com.helpbridge.dao.UserDao;
import com.helpbridge.dao.WorkRequestDao;
import com.helpbridge.exception.ValidationException;
import com.helpbridge.model.AssignmentRequest;
import com.helpbridge.model.ConfirmationRequest;
import com.helpbridge.model.HistoryEntry;
import com.helpbridge.model.OrgType;
import com.helpbridge.model.Organization;
import com.helpbridge.model.PartsApprovalRequest;
import com.helpbridge.model.Priority;
import com.helpbridge.model.RequestCategory;
import com.helpbridge.model.RequestStatus;
import com.helpbridge.model.RequestType;
import com.helpbridge.model.Role;
import com.helpbridge.model.ServiceRequest;
import com.helpbridge.model.SupportRequest;
import com.helpbridge.model.UserAccount;
import com.helpbridge.model.WorkRequest;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

import static com.helpbridge.model.RequestStatus.*;

/**
 * The business process of HelpBridge. Every method is one user action; it checks the
 * user is allowed to do it, changes every affected work request in a single database
 * transaction, and writes the audit trail.
 *
 * Flow: Employee --SUPPORT--> Client IT --SERVICE--> Service Desk --ASSIGNMENT--> Technician
 *       Technician --PARTS_APPROVAL--> Client IT, Technician --CONFIRMATION--> Employee
 */
public class WorkflowService {

    private final WorkRequestDao requests = new WorkRequestDao();
    private final HistoryDao history = new HistoryDao();
    private final OrganizationDao orgs = new OrganizationDao();
    private final UserDao users = new UserDao();

    // ================================================================== queries for each screen

    public List<WorkRequest> mySupportRequests(UserAccount employee) {
        return requests.findBySender(employee.getId(), RequestType.SUPPORT);
    }

    public List<WorkRequest> myConfirmations(UserAccount employee) {
        return requests.findByReceiver(employee.getId(), RequestType.CONFIRMATION);
    }

    public List<WorkRequest> supportQueue(UserAccount clientAdmin) {
        return requests.findByReceiverOrg(clientAdmin.getOrganizationId(), RequestType.SUPPORT);
    }

    public List<WorkRequest> escalatedByMyOrg(UserAccount clientAdmin) {
        return requests.findBySenderOrg(clientAdmin.getOrganizationId(), RequestType.SERVICE);
    }

    public List<WorkRequest> partsApprovalsForMyOrg(UserAccount clientAdmin) {
        return requests.findByReceiverOrg(clientAdmin.getOrganizationId(), RequestType.PARTS_APPROVAL);
    }

    public List<WorkRequest> incomingServiceRequests(UserAccount manager) {
        return requests.findByReceiverOrg(manager.getOrganizationId(), RequestType.SERVICE);
    }

    public List<WorkRequest> assignmentsByMyDesk(UserAccount manager) {
        return requests.findBySenderOrg(manager.getOrganizationId(), RequestType.ASSIGNMENT);
    }

    public List<WorkRequest> myAssignments(UserAccount technician) {
        return requests.findByReceiver(technician.getId(), RequestType.ASSIGNMENT);
    }

    public List<WorkRequest> myPartsRequests(UserAccount technician) {
        return requests.findBySender(technician.getId(), RequestType.PARTS_APPROVAL);
    }

    public List<WorkRequest> chain(WorkRequest request) {
        return requests.findChain(request.getId());
    }

    public List<HistoryEntry> historyOf(List<WorkRequest> chain) {
        return history.findForRequests(chain.stream().map(WorkRequest::getId).toList());
    }

    // ================================================================== WR1: employee -> client IT

    public WorkRequest submitSupportRequest(UserAccount employee, String title, String description,
                                            RequestCategory category, Priority priority, Integer assetId) {
        requireRole(employee, Role.EMPLOYEE);
        String cleanTitle = Validators.text(title, "Title", 5, 150);
        String cleanDescription = Validators.text(description, "Description", 10, 2000);
        Validators.required(category, "category");
        Validators.required(priority, "priority");
        Organization it = orgs.findFirst(employee.getEnterpriseId(), OrgType.CLIENT_IT)
                .orElseThrow(() -> new ValidationException("Your company has no IT Department set up yet. Please contact your administrator."));

        return Database.inTransaction(c -> {
            WorkRequest r = new SupportRequest();
            r.setTitle(cleanTitle);
            r.setDescription(cleanDescription);
            r.setCategory(category);
            r.setPriority(priority);
            r.setSenderId(employee.getId());
            r.setReceiverOrgId(it.getId());
            r.setAssetId(assetId);
            requests.insert(c, r);
            history.add(c, r.getId(), employee.getId(), "SUBMITTED", "Request submitted to " + it.getName());
            return r;
        });
    }

    public void cancelSupportRequest(UserAccount employee, WorkRequest request) {
        Database.inTransaction(c -> {
            WorkRequest r = requests.lock(c, request.getId());
            requireType(r, RequestType.SUPPORT);
            Validators.check(r.getSenderId() == employee.getId(), "You can only cancel your own requests.");
            r.moveTo(CANCELLED);
            requests.update(c, r);
            history.add(c, r.getId(), employee.getId(), "CANCELLED", "Cancelled by the employee");
            return null;
        });
    }

    public void resolveInternally(UserAccount admin, WorkRequest request, String note) {
        String cleanNote = Validators.text(note, "Resolution note", 5, 2000);
        Database.inTransaction(c -> {
            WorkRequest r = lockForReceiverOrg(c, admin, request, RequestType.SUPPORT);
            r.moveTo(RESOLVED);
            r.setReceiverId(admin.getId());
            r.setResolutionNote(cleanNote);
            r.setResolvedAt(LocalDateTime.now());
            requests.update(c, r);
            history.add(c, r.getId(), admin.getId(), "RESOLVED", cleanNote);
            return null;
        });
    }

    public void rejectSupportRequest(UserAccount admin, WorkRequest request, String reason) {
        String cleanReason = Validators.text(reason, "Reason", 5, 2000);
        Database.inTransaction(c -> {
            WorkRequest r = lockForReceiverOrg(c, admin, request, RequestType.SUPPORT);
            r.moveTo(REJECTED);
            r.setReceiverId(admin.getId());
            r.setResolutionNote(cleanReason);
            requests.update(c, r);
            history.add(c, r.getId(), admin.getId(), "REJECTED", cleanReason);
            return null;
        });
    }

    // ================================================================== WR2: client IT -> service provider

    public WorkRequest escalate(UserAccount admin, WorkRequest request, Organization serviceDesk,
                                Priority priority, String notes) {
        Validators.required(serviceDesk, "service provider");
        Validators.required(priority, "priority");
        Validators.check(serviceDesk.getType() == OrgType.SERVICE_DESK, "Requests can only be escalated to a service desk.");
        String cleanNotes = notes == null ? "" : notes.trim();
        Validators.check(cleanNotes.length() <= 1000, "Notes must be at most 1000 characters.");

        return Database.inTransaction(c -> {
            WorkRequest support = lockForReceiverOrg(c, admin, request, RequestType.SUPPORT);
            support.moveTo(ESCALATED);
            support.setReceiverId(admin.getId());
            requests.update(c, support);

            WorkRequest service = new ServiceRequest();
            service.setTitle(support.getTitle());
            service.setDescription(support.getDescription()
                    + (cleanNotes.isEmpty() ? "" : "\n\nNotes from client IT: " + cleanNotes));
            service.setCategory(support.getCategory());
            service.setPriority(priority);
            service.setSenderId(admin.getId());
            service.setReceiverOrgId(serviceDesk.getId());
            service.setParentId(support.getId());
            service.setAssetId(support.getAssetId());
            requests.insert(c, service);

            history.add(c, support.getId(), admin.getId(), "ESCALATED", "Escalated to " + serviceDesk.getFullName());
            history.add(c, service.getId(), admin.getId(), "CREATED",
                    "Service request created from support request #" + support.getId());
            return service;
        });
    }

    public void rejectServiceRequest(UserAccount manager, WorkRequest request, String reason) {
        String cleanReason = Validators.text(reason, "Reason", 5, 2000);
        Database.inTransaction(c -> {
            WorkRequest service = lockForReceiverOrg(c, manager, request, RequestType.SERVICE);
            service.moveTo(REJECTED);
            service.setReceiverId(manager.getId());
            service.setResolutionNote(cleanReason);
            requests.update(c, service);
            history.add(c, service.getId(), manager.getId(), "REJECTED", cleanReason);

            if (service.getParentId() != null) {
                WorkRequest support = requests.lock(c, service.getParentId());
                if (support.canMoveTo(PENDING)) {
                    support.moveTo(PENDING);
                    requests.update(c, support);
                    history.add(c, support.getId(), manager.getId(), "RETURNED",
                            "Returned by " + service.getReceiverEnterpriseName() + ": " + cleanReason);
                }
            }
            return null;
        });
    }

    // ================================================================== WR3: service desk -> technician

    public WorkRequest assignTechnician(UserAccount manager, WorkRequest request, UserAccount technician) {
        Validators.required(technician, "technician");
        Validators.check(technician.getRole() == Role.TECHNICIAN, "Work can only be assigned to a technician.");
        Validators.check(technician.isActive(), technician.getFullName() + "'s account is inactive.");
        Validators.check(technician.getEnterpriseId() == manager.getEnterpriseId(),
                "You can only assign technicians from your own company.");

        return Database.inTransaction(c -> {
            WorkRequest service = lockForReceiverOrg(c, manager, request, RequestType.SERVICE);
            service.moveTo(ASSIGNED);
            service.setReceiverId(manager.getId());
            requests.update(c, service);

            WorkRequest assignment = new AssignmentRequest();
            assignment.setTitle(shorten("Assignment: " + service.getTitle()));
            assignment.setDescription(service.getDescription());
            assignment.setCategory(service.getCategory());
            assignment.setPriority(service.getPriority());
            assignment.setSenderId(manager.getId());
            assignment.setReceiverId(technician.getId());
            assignment.setReceiverOrgId(technician.getOrganizationId());
            assignment.setParentId(service.getId());
            assignment.setAssetId(service.getAssetId());
            requests.insert(c, assignment);

            history.add(c, service.getId(), manager.getId(), "ASSIGNED", "Assigned to " + technician.getFullName());
            history.add(c, assignment.getId(), manager.getId(), "CREATED", "Assigned to " + technician.getFullName());
            return assignment;
        });
    }

    public void acceptAssignment(UserAccount technician, WorkRequest request) {
        Database.inTransaction(c -> {
            WorkRequest a = lockForReceiver(c, technician, request, RequestType.ASSIGNMENT);
            a.moveTo(ACCEPTED);
            requests.update(c, a);
            history.add(c, a.getId(), technician.getId(), "ACCEPTED", "Assignment accepted");
            return null;
        });
    }

    public void declineAssignment(UserAccount technician, WorkRequest request, String reason) {
        String cleanReason = Validators.text(reason, "Reason", 5, 1000);
        Database.inTransaction(c -> {
            WorkRequest a = lockForReceiver(c, technician, request, RequestType.ASSIGNMENT);
            a.moveTo(DECLINED);
            a.setResolutionNote(cleanReason);
            requests.update(c, a);
            history.add(c, a.getId(), technician.getId(), "DECLINED", cleanReason);

            WorkRequest service = requests.lock(c, a.getParentId());
            service.moveTo(OPEN);
            requests.update(c, service);
            history.add(c, service.getId(), technician.getId(), "UNASSIGNED",
                    technician.getFullName() + " declined: " + cleanReason);
            return null;
        });
    }

    public void startWork(UserAccount technician, WorkRequest request) {
        Database.inTransaction(c -> {
            WorkRequest a = lockForReceiver(c, technician, request, RequestType.ASSIGNMENT);
            a.moveTo(IN_PROGRESS);
            requests.update(c, a);
            WorkRequest service = requests.lock(c, a.getParentId());
            service.moveTo(IN_PROGRESS);
            requests.update(c, service);
            history.add(c, a.getId(), technician.getId(), "STARTED", "Work started");
            history.add(c, service.getId(), technician.getId(), "STARTED", technician.getFullName() + " started work");
            return null;
        });
    }

    // ================================================================== WR4: technician -> client IT

    public WorkRequest requestPartsApproval(UserAccount technician, WorkRequest request, String item,
                                            String justification, BigDecimal cost) {
        String cleanItem = Validators.text(item, "Part or item", 2, 100);
        String cleanJustification = Validators.text(justification, "Justification", 10, 1000);
        Validators.required(cost, "cost");
        Validators.check(cost.compareTo(BigDecimal.ZERO) > 0, "The estimated cost must be more than $0.");
        Validators.check(cost.compareTo(new BigDecimal("100000")) <= 0, "The estimated cost must be at most $100,000.");

        return Database.inTransaction(c -> {
            WorkRequest a = lockForReceiver(c, technician, request, RequestType.ASSIGNMENT);
            Validators.check(a.getStatus() == IN_PROGRESS, "Start work on the assignment before requesting parts.");
            WorkRequest service = requests.lock(c, a.getParentId());

            WorkRequest parts = new PartsApprovalRequest();
            parts.setTitle(shorten("Parts approval: " + cleanItem));
            parts.setDescription(cleanJustification);
            parts.setCategory(service.getCategory());
            parts.setPriority(service.getPriority());
            parts.setSenderId(technician.getId());
            parts.setReceiverOrgId(service.getSenderOrgId());   // the client IT department that escalated
            parts.setParentId(service.getId());
            parts.setAssetId(service.getAssetId());
            parts.setEstimatedCost(cost);
            requests.insert(c, parts);

            String costText = "$" + cost.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();
            history.add(c, parts.getId(), technician.getId(), "SUBMITTED", "Parts approval requested: " + costText);
            history.add(c, service.getId(), technician.getId(), "PARTS_REQUESTED", cleanItem + " (" + costText + ")");
            return parts;
        });
    }

    public void decidePartsApproval(UserAccount admin, WorkRequest request, boolean approve, String note) {
        String cleanNote = approve
                ? (note == null || note.isBlank() ? "Approved" : note.trim())
                : Validators.text(note, "Reason for denying", 5, 1000);
        Database.inTransaction(c -> {
            WorkRequest parts = lockForReceiverOrg(c, admin, request, RequestType.PARTS_APPROVAL);
            parts.moveTo(approve ? APPROVED : DENIED);
            parts.setReceiverId(admin.getId());
            parts.setResolutionNote(cleanNote);
            requests.update(c, parts);
            history.add(c, parts.getId(), admin.getId(), approve ? "APPROVED" : "DENIED", cleanNote);
            history.add(c, parts.getParentId(), admin.getId(), approve ? "PARTS_APPROVED" : "PARTS_DENIED",
                    parts.getTitle() + ": " + cleanNote);
            return null;
        });
    }

    // ================================================================== WR5: technician -> employee

    public WorkRequest markResolved(UserAccount technician, WorkRequest request, String resolution) {
        String cleanResolution = Validators.text(resolution, "Resolution", 10, 2000);
        return Database.inTransaction(c -> {
            WorkRequest a = lockForReceiver(c, technician, request, RequestType.ASSIGNMENT);
            Validators.check(a.getStatus() == IN_PROGRESS, "Start work on the assignment before resolving it.");
            WorkRequest service = requests.lock(c, a.getParentId());
            boolean partsPending = requests.children(c, service.getId(), RequestType.PARTS_APPROVAL).stream()
                    .anyMatch(p -> p.getStatus() == PENDING);
            Validators.check(!partsPending, "A parts approval is still waiting for the client's decision.\n"
                    + "Wait for it to be approved or denied before resolving.");
            Validators.check(service.getParentId() != null, "This service request is not linked to an employee request.");
            WorkRequest support = requests.lock(c, service.getParentId());

            a.moveTo(COMPLETED);
            requests.update(c, a);
            service.moveTo(RESOLVED);
            service.setResolutionNote(cleanResolution);
            requests.update(c, service);

            WorkRequest confirmation = new ConfirmationRequest();
            confirmation.setTitle(shorten("Please confirm: " + support.getTitle()));
            confirmation.setDescription(cleanResolution);
            confirmation.setCategory(service.getCategory());
            confirmation.setPriority(service.getPriority());
            confirmation.setSenderId(technician.getId());
            confirmation.setReceiverId(support.getSenderId());
            confirmation.setReceiverOrgId(support.getSenderOrgId());
            confirmation.setParentId(service.getId());
            confirmation.setAssetId(service.getAssetId());
            requests.insert(c, confirmation);

            history.add(c, a.getId(), technician.getId(), "COMPLETED", "Work completed");
            history.add(c, service.getId(), technician.getId(), "RESOLVED", cleanResolution);
            history.add(c, confirmation.getId(), technician.getId(), "CREATED",
                    "Asked " + support.getSenderName() + " to confirm the fix");
            return confirmation;
        });
    }

    public void confirmResolution(UserAccount employee, WorkRequest request, String comment) {
        String cleanComment = comment == null || comment.isBlank() ? "Confirmed the problem is fixed" : comment.trim();
        Validators.check(cleanComment.length() <= 500, "Comment must be at most 500 characters.");
        Database.inTransaction(c -> {
            WorkRequest conf = lockForReceiver(c, employee, request, RequestType.CONFIRMATION);
            conf.moveTo(CONFIRMED);
            requests.update(c, conf);

            LocalDateTime now = LocalDateTime.now();
            WorkRequest service = requests.lock(c, conf.getParentId());
            service.moveTo(CLOSED);
            service.setResolvedAt(now);
            requests.update(c, service);

            if (service.getParentId() != null) {
                WorkRequest support = requests.lock(c, service.getParentId());
                support.moveTo(CLOSED);
                support.setResolutionNote(service.getResolutionNote());
                support.setResolvedAt(now);
                requests.update(c, support);
                history.add(c, support.getId(), employee.getId(), "CLOSED", "Closed after the fix was confirmed");
            }
            history.add(c, conf.getId(), employee.getId(), "CONFIRMED", cleanComment);
            history.add(c, service.getId(), employee.getId(), "CLOSED", "Closed after the employee confirmed the fix");
            return null;
        });
    }

    public void reopen(UserAccount employee, WorkRequest request, String reason) {
        String cleanReason = Validators.text(reason, "Reason", 5, 1000);
        Database.inTransaction(c -> {
            WorkRequest conf = lockForReceiver(c, employee, request, RequestType.CONFIRMATION);
            conf.moveTo(REOPENED);
            conf.setResolutionNote(cleanReason);
            requests.update(c, conf);

            WorkRequest service = requests.lock(c, conf.getParentId());
            service.moveTo(IN_PROGRESS);
            requests.update(c, service);

            requests.children(c, service.getId(), RequestType.ASSIGNMENT).stream()
                    .filter(a -> a.getStatus() == COMPLETED)
                    .findFirst()
                    .ifPresent(a -> reopenAssignment(c, a, employee, cleanReason));

            history.add(c, conf.getId(), employee.getId(), "REOPENED", cleanReason);
            history.add(c, service.getId(), employee.getId(), "REOPENED", "Employee reopened: " + cleanReason);
            return null;
        });
    }

    private void reopenAssignment(Connection c, WorkRequest assignment, UserAccount employee, String reason) {
        try {
            WorkRequest a = requests.lock(c, assignment.getId());
            a.moveTo(IN_PROGRESS);
            requests.update(c, a);
            history.add(c, a.getId(), employee.getId(), "REOPENED", "Back to work: " + reason);
        } catch (SQLException e) {
            throw com.helpbridge.exception.DataAccessException.from(e);
        }
    }

    // ================================================================== helpers

    /** Technicians in the manager's company with their number of active assignments. */
    public List<TechnicianLoad> technicianWorkload(UserAccount manager) {
        List<WorkRequest> assignments = assignmentsByMyDesk(manager);
        return users.findByEnterpriseAndRole(manager.getEnterpriseId(), Role.TECHNICIAN).stream()
                .filter(UserAccount::isActive)
                .map(t -> new TechnicianLoad(t, (int) assignments.stream()
                        .filter(a -> t.getId() == (a.getReceiverId() == null ? -1 : a.getReceiverId()))
                        .filter(a -> isActiveAssignment(a.getStatus()))
                        .count()))
                .toList();
    }

    public static boolean isActiveAssignment(RequestStatus s) {
        return s == ASSIGNED || s == ACCEPTED || s == IN_PROGRESS;
    }

    /** A technician and how many open assignments they have. */
    public record TechnicianLoad(UserAccount technician, int activeAssignments) {
        @Override
        public String toString() {
            return technician.getFullName() + "  (" + activeAssignments + " active)";
        }
    }

    private WorkRequest lockForReceiverOrg(Connection c, UserAccount user, WorkRequest request, RequestType type)
            throws SQLException {
        WorkRequest r = requests.lock(c, request.getId());
        requireType(r, type);
        if (r.getReceiverOrgId() != user.getOrganizationId()) {
            throw new ValidationException("This request was sent to " + r.getReceiverOrgName() + ", not your organization.");
        }
        return r;
    }

    private WorkRequest lockForReceiver(Connection c, UserAccount user, WorkRequest request, RequestType type)
            throws SQLException {
        WorkRequest r = requests.lock(c, request.getId());
        requireType(r, type);
        if (r.getReceiverId() == null || r.getReceiverId() != user.getId()) {
            throw new ValidationException("This request is addressed to someone else.");
        }
        return r;
    }

    private static void requireType(WorkRequest r, RequestType type) {
        if (r.getType() != type) {
            throw new ValidationException("Please select a " + type.label() + ".");
        }
    }

    private static void requireRole(UserAccount user, Role role) {
        if (user.getRole() != role) {
            throw new ValidationException("This action is only available to the " + role.label() + " role.");
        }
    }

    private static String shorten(String text) {
        return text.length() <= 150 ? text : text.substring(0, 147) + "...";
    }
}
