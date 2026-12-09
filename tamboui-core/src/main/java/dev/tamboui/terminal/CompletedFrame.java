/*
 * Copyright TamboUI Contributors
 * SPDX-License-Identifier: MIT
 */
package dev.tamboui.terminal;

import java.util.Optional;

import dev.tamboui.buffer.Buffer;
import dev.tamboui.layout.Rect;
import dev.tamboui.style.MouseCursor;

/**
 * Represents a completed frame after rendering.
 */
public final class CompletedFrame {
    private final Buffer buffer;
    private final Rect area;
    private final MouseCursorRegions mouseCursorRegions;

    /**
     * Creates a completed frame with the given buffer and area.
     *
     * @param buffer the rendered buffer
     * @param area   the area that was rendered
     */
    public CompletedFrame(Buffer buffer, Rect area) {
        this(buffer, area, MouseCursorRegions.EMPTY);
    }

    /**
     * Creates a completed frame with the given buffer, area, and mouse cursor regions.
     *
     * @param buffer             the rendered buffer
     * @param area               the area that was rendered
     * @param mouseCursorRegions the mouse cursor regions registered during rendering
     */
    CompletedFrame(Buffer buffer, Rect area, MouseCursorRegions mouseCursorRegions) {
        this.buffer = buffer;
        this.area = area;
        this.mouseCursorRegions = mouseCursorRegions != null ? mouseCursorRegions : MouseCursorRegions.EMPTY;
    }

    /**
     * Returns the rendered buffer.
     *
     * @return the buffer
     */
    public Buffer buffer() {
        return buffer;
    }

    /**
     * Returns the area that was rendered.
     *
     * @return the rendered area
     */
    public Rect area() {
        return area;
    }

    /**
     * Returns the mouse cursor shape registered for the given cell coordinates, if any.
     * <p>
     * Regions are evaluated in reverse painter's order so the topmost region
     * containing {@code (x, y)} wins.
     *
     * @param x the 0-based column coordinate
     * @param y the 0-based row coordinate
     * @return the mouse cursor at {@code (x, y)}, or empty if no region covers it
     */
    public Optional<MouseCursor> mouseCursorAt(int x, int y) {
        return mouseCursorRegions.cursorAt(x, y);
    }

    /**
     * Returns the mouse cursor shape if every cell in this frame's {@link #area()}
     * resolves to that same cursor shape.
     * <p>
     * This is useful when pointer coordinates have not yet been observed (for
     * example, right after startup or during a full-screen busy state) and the
     * cursor can be safely applied without knowing the pointer position.
     *
     * @return the uniform mouse cursor for the entire frame, or empty if not uniform
     */
    public Optional<MouseCursor> uniformMouseCursor() {
        return mouseCursorRegions.uniformCursor(area);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof CompletedFrame && equals((CompletedFrame) o);
    }

    /**
     * Checks equality against another {@link CompletedFrame}.
     *
     * @param other the other completed frame
     * @return {@code true} if buffer, area, and cursor regions match
     */
    public boolean equals(CompletedFrame other) {
        return this == other || other != null
                && buffer.equals(other.buffer)
                && area.equals(other.area)
                && mouseCursorRegions.equals(other.mouseCursorRegions);
    }

    @Override
    public int hashCode() {
        int result = buffer.hashCode();
        result = 31 * result + area.hashCode();
        result = 31 * result + mouseCursorRegions.hashCode();
        return result;
    }

    @Override
    public String toString() {
        return String.format("CompletedFrame[buffer=%s, area=%s]", buffer, area);
    }
}
