package com.helpbridge.model;

public enum RequestCategory {
    HARDWARE("Hardware"), SOFTWARE("Software"), NETWORK("Network / VPN"),
    ACCOUNT_ACCESS("Account & access"), EMAIL("Email"), PRINTER("Printer"), OTHER("Other");

    private final String label;

    RequestCategory(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
