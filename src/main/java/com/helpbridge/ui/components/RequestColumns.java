package com.helpbridge.ui.components;

import com.helpbridge.model.WorkRequest;

/** Ready-made table columns for work requests. */
public final class RequestColumns {

    private RequestColumns() {
    }

    public static Column<WorkRequest> id() {
        return new Column<>("ID", WorkRequest::getId, 50);
    }

    public static Column<WorkRequest> title() {
        return new Column<>("Title", WorkRequest::getTitle, 280);
    }

    public static Column<WorkRequest> type() {
        return new Column<>("Type", w -> w.getType().label(), 150);
    }

    public static Column<WorkRequest> category() {
        return new Column<>("Category", WorkRequest::getCategory, 110);
    }

    public static Column<WorkRequest> priority() {
        return new Column<>("Priority", WorkRequest::getPriority, 85);
    }

    public static Column<WorkRequest> status() {
        return new Column<>("Status", WorkRequest::getStatus, 105);
    }

    public static Column<WorkRequest> from() {
        return new Column<>("From", WorkRequest::getFromDisplay, 190);
    }

    public static Column<WorkRequest> to() {
        return new Column<>("To", WorkRequest::getToDisplay, 220);
    }

    public static Column<WorkRequest> handledBy() {
        return new Column<>("Handled by", w -> w.getReceiverName() == null ? "Not picked up yet" : w.getReceiverName(), 140);
    }

    public static Column<WorkRequest> senderEnterprise(String header) {
        return new Column<>(header, WorkRequest::getSenderEnterpriseName, 170);
    }

    public static Column<WorkRequest> receiverEnterprise(String header) {
        return new Column<>(header, WorkRequest::getReceiverEnterpriseName, 170);
    }

    public static Column<WorkRequest> device() {
        return new Column<>("Device", WorkRequest::getAssetTag, 95);
    }

    public static Column<WorkRequest> cost() {
        return new Column<>("Cost", WorkRequest::getEstimatedCost, 85);
    }

    public static Column<WorkRequest> created() {
        return new Column<>("Created", WorkRequest::getCreatedAt, 140);
    }

    public static Column<WorkRequest> updated() {
        return new Column<>("Last update", WorkRequest::getUpdatedAt, 140);
    }

    /** Status label, used by the status filter drop-down. */
    public static String statusKey(WorkRequest w) {
        return w.getStatus().label();
    }
}
