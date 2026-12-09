package dev.tamboui.style;

import java.util.Optional;

/**
 * Converts CSS string values to {@link MouseCursor} enum values.
 * <p>
 * Accepts any standard W3C CSS cursor name defined in {@link MouseCursor}
 * (for example {@code "default"}, {@code "pointer"}, {@code "text"},
 * {@code "col-resize"}, {@code "row-resize"}, {@code "grab"}), matched
 * case-insensitively with surrounding whitespace trimmed.
 *
 * @see MouseCursor
 * @see StandardProperties#CURSOR
 */
public final class MouseCursorConverter implements PropertyConverter<MouseCursor> {

    /**
     * Singleton instance of the mouse cursor converter.
     */
    public static final MouseCursorConverter INSTANCE = new MouseCursorConverter();

    /**
     * Creates the singleton converter instance.
     */
    private MouseCursorConverter() {
    }

    /**
     * Converts a CSS cursor value to a {@link MouseCursor}.
     *
     * @param value the raw CSS property value
     * @return the matching {@link MouseCursor}, or empty if unrecognized
     */
    @Override
    public Optional<MouseCursor> convert(String value) {
        return MouseCursor.fromName(value);
    }
}
