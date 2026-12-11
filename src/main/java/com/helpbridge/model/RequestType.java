package com.helpbridge.model;

/** The five kinds of work request that move work through the ecosystem. */
public enum RequestType {
    SUPPORT("Support Request", "Employee → Client IT", false),
    SERVICE("Service Request", "Client IT → Service Provider", true),
    ASSIGNMENT("Work Assignment", "Service Desk → Technician", false),
    PARTS_APPROVAL("Parts Approval", "Technician → Client IT", true),
    CONFIRMATION("Resolution Confirmation", "Technician → Employee", true);

    private final String label;
    private final String route;
    private final boolean crossEnterprise;

    RequestType(String label, String route, boolean crossEnterprise) {
        this.label = label;
        this.route = route;
        this.crossEnterprise = crossEnterprise;
    }

    public String label() { return label; }

    /** Who sends it to whom. */
    public String route() { return route; }

    /** True when this request travels between the two enterprises. */
    public boolean isCrossEnterprise() { return crossEnterprise; }

    @Override
    public String toString() {
        return label;
    }
}
