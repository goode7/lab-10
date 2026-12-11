package com.helpbridge.model;

/** Kinds of organization inside an enterprise. Work requests are routed by organization type. */
public enum OrgType {
    CLIENT_IT("IT Department", EnterpriseType.CLIENT),
    CLIENT_DEPARTMENT("Business Department", EnterpriseType.CLIENT),
    SERVICE_DESK("Service Desk", EnterpriseType.PROVIDER),
    FIELD_SUPPORT("Field Support Team", EnterpriseType.PROVIDER);

    private final String label;
    private final EnterpriseType enterpriseType;

    OrgType(String label, EnterpriseType enterpriseType) {
        this.label = label;
        this.enterpriseType = enterpriseType;
    }

    public String label() {
        return label;
    }

    public EnterpriseType enterpriseType() {
        return enterpriseType;
    }

    @Override
    public String toString() {
        return label;
    }
}
