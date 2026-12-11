package com.helpbridge.model;

public enum AssetCategory {
    LAPTOP("Laptop"), DESKTOP("Desktop"), PRINTER("Printer"), NETWORK("Network device"),
    PHONE("Phone"), SOFTWARE("Software licence"), OTHER("Other");

    private final String label;

    AssetCategory(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
