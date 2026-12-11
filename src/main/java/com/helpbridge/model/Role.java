package com.helpbridge.model;

/**
 * The four roles in HelpBridge: two normal users and two administrators,
 * spread across the two enterprises.
 */
public enum Role {
    EMPLOYEE("Employee", false, OrgType.CLIENT_DEPARTMENT),
    CLIENT_ADMIN("Client IT Administrator", true, OrgType.CLIENT_IT),
    SERVICE_MANAGER("Service Desk Manager", true, OrgType.SERVICE_DESK),
    TECHNICIAN("Technician", false, OrgType.FIELD_SUPPORT);

    private final String label;
    private final boolean admin;
    private final OrgType homeOrgType;

    Role(String label, boolean admin, OrgType homeOrgType) {
        this.label = label;
        this.admin = admin;
        this.homeOrgType = homeOrgType;
    }

    public String label() {
        return label;
    }

    public boolean isAdmin() {
        return admin;
    }

    /** The organization type a user with this role must belong to. */
    public OrgType homeOrgType() {
        return homeOrgType;
    }

    public EnterpriseType enterpriseType() {
        return homeOrgType.enterpriseType();
    }

    @Override
    public String toString() {
        return label;
    }
}
