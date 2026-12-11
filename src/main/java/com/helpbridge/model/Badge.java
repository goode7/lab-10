package com.helpbridge.model;

import java.awt.Color;

/** Implemented by enums that are shown as coloured badges in tables (status, priority, ...). */
public interface Badge {
    String label();

    Color color();
}
