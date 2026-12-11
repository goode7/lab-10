package com.helpbridge.model;

import java.awt.Color;

public enum Priority implements Badge {
    LOW("Low", new Color(0x607D8B)),
    MEDIUM("Medium", new Color(0x1565C0)),
    HIGH("High", new Color(0xE67E22)),
    CRITICAL("Critical", new Color(0xC62828));

    private final String label;
    private final Color color;

    Priority(String label, Color color) {
        this.label = label;
        this.color = color;
    }

    @Override public String label() { return label; }
    @Override public Color color() { return color; }
    @Override public String toString() { return label; }
}
