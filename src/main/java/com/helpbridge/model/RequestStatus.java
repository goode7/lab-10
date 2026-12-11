package com.helpbridge.model;

import java.awt.Color;

/** Every status a work request can be in. Which ones apply depends on the request type. */
public enum RequestStatus implements Badge {
    PENDING("Pending", new Color(0xB7791F)),
    OPEN("Open", new Color(0xB7791F)),
    ESCALATED("Escalated", new Color(0x6A1B9A)),
    ASSIGNED("Assigned", new Color(0x1565C0)),
    ACCEPTED("Accepted", new Color(0x1565C0)),
    IN_PROGRESS("In progress", new Color(0x0277BD)),
    RESOLVED("Resolved", new Color(0x2E7D32)),
    COMPLETED("Completed", new Color(0x2E7D32)),
    APPROVED("Approved", new Color(0x2E7D32)),
    CONFIRMED("Confirmed", new Color(0x2E7D32)),
    CLOSED("Closed", new Color(0x455A64)),
    REOPENED("Reopened", new Color(0xC62828)),
    REJECTED("Rejected", new Color(0xC62828)),
    DENIED("Denied", new Color(0xC62828)),
    DECLINED("Declined", new Color(0xC62828)),
    CANCELLED("Cancelled", new Color(0x757575));

    private final String label;
    private final Color color;

    RequestStatus(String label, Color color) {
        this.label = label;
        this.color = color;
    }

    @Override public String label() { return label; }
    @Override public Color color() { return color; }
    @Override public String toString() { return label; }
}
