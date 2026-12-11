package com.helpbridge.ui.components;

/** A combo-box entry that can also represent "none" (value = null). */
public record Choice<T>(String label, T value) {
    @Override
    public String toString() {
        return label;
    }
}
