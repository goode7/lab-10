package com.helpbridge.model;

import java.awt.Color;

public enum AssetStatus implements Badge {
    IN_USE("In use", new Color(0x2E7D32)),
    IN_REPAIR("In repair", new Color(0xE67E22)),
    SPARE("Spare", new Color(0x1565C0)),
    RETIRED("Retired", new Color(0x757575));

    private final String label;
    private final Color color;

    AssetStatus(String label, Color color) {
        this.label = label;
        this.color = color;
    }

    @Override public String label() { return label; }
    @Override public Color color() { return color; }
    @Override public String toString() { return label; }
}
