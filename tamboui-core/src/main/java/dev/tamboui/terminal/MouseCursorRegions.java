package dev.tamboui.terminal;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import dev.tamboui.layout.Rect;
import dev.tamboui.style.MouseCursor;

/**
 * Immutable snapshot of mouse cursor regions registered during a frame render,
 * stored in painter's order (earliest rendered first, topmost rendered last).
 */
final class MouseCursorRegions {

    /** Shared empty instance to avoid allocations when no cursor regions are registered. */
    static final MouseCursorRegions EMPTY = new MouseCursorRegions(Collections.emptyList());

    /** Regions in painter's order. */
    private final List<Region> regions;

    /**
     * Creates a regions container wrapping the given list.
     *
     * @param regions the unmodifiable list of regions in painter's order
     */
    private MouseCursorRegions(List<Region> regions) {
        this.regions = regions;
    }

    /**
     * Creates an immutable snapshot from the given list of regions.
     *
     * @param regions the list of regions in painter's order, may be null or empty
     * @return an immutable {@link MouseCursorRegions} instance
     */
    static MouseCursorRegions copyOf(List<Region> regions) {
        if (regions == null || regions.isEmpty()) {
            return EMPTY;
        }
        return new MouseCursorRegions(Collections.unmodifiableList(new ArrayList<>(regions)));
    }

    /**
     * Returns whether no cursor regions are registered.
     *
     * @return {@code true} if empty
     */
    boolean isEmpty() {
        return regions.isEmpty();
    }

    /**
     * Hit-tests the registered regions at the given terminal cell coordinates.
     * <p>
     * Regions are searched in reverse painter's order so the topmost rendered
     * region containing {@code (x, y)} wins.
     *
     * @param x the 0-based column coordinate
     * @param y the 0-based row coordinate
     * @return the cursor at {@code (x, y)}, or empty if no region covers it
     */
    Optional<MouseCursor> cursorAt(int x, int y) {
        return cursorAt(regions, x, y);
    }

    /**
     * Hit-tests a region list in reverse painter's order at {@code (x, y)}.
     *
     * @param regions the regions in painter's order, may be null
     * @param x       the 0-based column coordinate
     * @param y       the 0-based row coordinate
     * @return the topmost cursor at {@code (x, y)}, or empty if none matches
     */
    static Optional<MouseCursor> cursorAt(List<Region> regions, int x, int y) {
        if (regions == null || regions.isEmpty()) {
            return Optional.empty();
        }
        for (int i = regions.size() - 1; i >= 0; i--) {
            Region region = regions.get(i);
            if (region.area.contains(x, y)) {
                return Optional.of(region.cursor);
            }
        }
        return Optional.empty();
    }

    /**
     * Returns the cursor shape if and only if every cell in {@code frameArea}
     * resolves to that same cursor shape.
     * <p>
     * Used before any mouse event has reported pointer coordinates: a uniform
     * full-frame cursor (such as {@link MouseCursor#WAIT} during a blocking
     * operation or a full-screen text editor) can be applied immediately without
     * risking showing the wrong shape for a sub-region.
     *
     * @param frameArea the full frame area
     * @return the uniform cursor covering {@code frameArea}, or empty if not uniform
     */
    Optional<MouseCursor> uniformCursor(Rect frameArea) {
        // Walk backwards from the topmost region while the cursor matches; if we
        // encounter a region that covers the entire frameArea before seeing any
        // differing cursor above it, every cell in frameArea is guaranteed to
        // resolve to that cursor.
        if (regions.isEmpty() || frameArea == null || frameArea.isEmpty()) {
            return Optional.empty();
        }
        MouseCursor expected = regions.get(regions.size() - 1).cursor;
        for (int i = regions.size() - 1; i >= 0; i--) {
            Region region = regions.get(i);
            if (region.cursor != expected) {
                return Optional.empty();
            }
            if (covers(region.area, frameArea)) {
                return Optional.of(expected);
            }
        }
        return Optional.empty();
    }

    /**
     * Returns whether {@code outer} completely covers {@code target}.
     *
     * @param outer  the candidate covering rectangle
     * @param target the rectangle to be covered
     * @return {@code true} if every cell of {@code target} is inside {@code outer}
     */
    private static boolean covers(Rect outer, Rect target) {
        return outer.left() <= target.left()
                && outer.top() <= target.top()
                && outer.right() >= target.right()
                && outer.bottom() >= target.bottom();
    }

    /**
     * Checks equality against another object.
     *
     * @param o the object to compare
     * @return {@code true} if both contain equal region lists
     */
    @Override
    public boolean equals(Object o) {
        return o instanceof MouseCursorRegions && equals((MouseCursorRegions) o);
    }

    /**
     * Checks equality against another {@link MouseCursorRegions}.
     *
     * @param other the other instance
     * @return {@code true} if both contain equal region lists
     */
    boolean equals(MouseCursorRegions other) {
        return this == other || other != null && regions.equals(other.regions);
    }

    /**
     * Returns the hash code of the region list.
     *
     * @return hash code
     */
    @Override
    public int hashCode() {
        return regions.hashCode();
    }

    /**
     * Returns a string representation of the registered cursor regions.
     *
     * @return string representation
     */
    @Override
    public String toString() {
        return regions.toString();
    }

    /**
     * A single rectangular area associated with a {@link MouseCursor}.
     */
    static final class Region {

        /** The non-empty rectangular area. */
        final Rect area;

        /** The cursor shape for the area. */
        final MouseCursor cursor;

        /**
         * Creates a new cursor region.
         *
         * @param area   the area (must not be null)
         * @param cursor the cursor shape (must not be null)
         */
        Region(Rect area, MouseCursor cursor) {
            this.area = Objects.requireNonNull(area, "area must not be null");
            this.cursor = Objects.requireNonNull(cursor, "cursor must not be null");
        }

        /**
         * Checks equality against another object.
         *
         * @param o the object to compare
         * @return {@code true} if area and cursor match
         */
        @Override
        public boolean equals(Object o) {
            return o instanceof Region && equals((Region) o);
        }

        /**
         * Checks equality against another {@link Region}.
         *
         * @param other the other region
         * @return {@code true} if area and cursor match
         */
        boolean equals(Region other) {
            return this == other || other != null && cursor == other.cursor && area.equals(other.area);
        }

        /**
         * Returns the hash code of this region.
         *
         * @return hash code
         */
        @Override
        public int hashCode() {
            return 31 * area.hashCode() + cursor.hashCode();
        }

        /**
         * Returns a string representation of this region.
         *
         * @return string representation
         */
        @Override
        public String toString() {
            return "Region[area=" + area + ", cursor=" + cursor + "]";
        }
    }
}
