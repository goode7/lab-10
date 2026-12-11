package com.helpbridge.ui.components;

import java.util.function.Function;

/** Describes one table column: its header, how to read the value from a row, and its width. */
public record Column<T>(String name, Function<T, Object> value, int width) {
}
