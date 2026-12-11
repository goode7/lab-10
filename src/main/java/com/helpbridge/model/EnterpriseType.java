package com.helpbridge.model;

/** The two kinds of enterprise in the ecosystem. */
public enum EnterpriseType {
    CLIENT("Client Company"),
    PROVIDER("IT Service Provider");

    private final String label;

    EnterpriseType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
