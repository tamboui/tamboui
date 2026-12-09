package dev.tamboui.style;

import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Standard mouse pointer cursor shapes for terminal emulators supporting the
 * OSC 22 pointer shape protocol.
 * <p>
 * Cursor names follow the W3C CSS Basic User Interface specification, which is
 * the canonical shape vocabulary used by OSC 22 (Kitty, Ghostty, Foot, WezTerm,
 * Alacritty, and other compatible terminals).
 *
 * @see dev.tamboui.terminal.Frame#setMouseCursor(dev.tamboui.layout.Rect, MouseCursor)
 * @see dev.tamboui.terminal.Backend#setMouseCursor(MouseCursor)
 * @see StandardProperties#CURSOR
 */
public enum MouseCursor {

    /** Platform-dependent default cursor, typically an arrow. */
    DEFAULT("default"),

    /** A context menu is available under the pointer. */
    CONTEXT_MENU("context-menu"),

    /** Help information is available under the pointer. */
    HELP("help"),

    /** Pointer indicating an interactive link or clickable control, typically a hand. */
    POINTER("pointer"),

    /** Background operation in progress while the UI remains interactive. */
    PROGRESS("progress"),

    /** Application is busy and the user should wait. */
    WAIT("wait"),

    /** A table cell or set of cells can be selected. */
    CELL("cell"),

    /** Crosshair cursor for precise selection or drawing. */
    CROSSHAIR("crosshair"),

    /** Text selection I-beam cursor. */
    TEXT("text"),

    /** Vertical text selection cursor. */
    VERTICAL_TEXT("vertical-text"),

    /** An alias or shortcut is to be created. */
    ALIAS("alias"),

    /** Something is to be copied. */
    COPY("copy"),

    /** Something is to be moved. */
    MOVE("move"),

    /** A dragged item cannot be dropped at the current location. */
    NO_DROP("no-drop"),

    /** The requested action will not be carried out. */
    NOT_ALLOWED("not-allowed"),

    /** Something can be grabbed (dragged to be moved). */
    GRAB("grab"),

    /** Something is currently being grabbed (dragged). */
    GRABBING("grabbing"),

    /** East (right) edge resize cursor. */
    E_RESIZE("e-resize"),

    /** North (top) edge resize cursor. */
    N_RESIZE("n-resize"),

    /** North-east (top-right) corner resize cursor. */
    NE_RESIZE("ne-resize"),

    /** North-west (top-left) corner resize cursor. */
    NW_RESIZE("nw-resize"),

    /** South (bottom) edge resize cursor. */
    S_RESIZE("s-resize"),

    /** South-east (bottom-right) corner resize cursor. */
    SE_RESIZE("se-resize"),

    /** South-west (bottom-left) corner resize cursor. */
    SW_RESIZE("sw-resize"),

    /** West (left) edge resize cursor. */
    W_RESIZE("w-resize"),

    /** Bidirectional east-west (horizontal) resize cursor. */
    EW_RESIZE("ew-resize"),

    /** Bidirectional north-south (vertical) resize cursor. */
    NS_RESIZE("ns-resize"),

    /** Bidirectional north-east/south-west diagonal resize cursor. */
    NESW_RESIZE("nesw-resize"),

    /** Bidirectional north-west/south-east diagonal resize cursor. */
    NWSE_RESIZE("nwse-resize"),

    /** Column/horizontal split-pane resize cursor. */
    COL_RESIZE("col-resize"),

    /** Row/vertical split-pane resize cursor. */
    ROW_RESIZE("row-resize"),

    /** Omnidirectional scrolling/panning cursor. */
    ALL_SCROLL("all-scroll"),

    /** Zoom-in cursor. */
    ZOOM_IN("zoom-in"),

    /** Zoom-out cursor. */
    ZOOM_OUT("zoom-out");

    /** Lookup map from lowercase CSS cursor name to enum constant. */
    private static final Map<String, MouseCursor> BY_NAME;

    static {
        Map<String, MouseCursor> map = new HashMap<>();
        for (MouseCursor cursor : values()) {
            map.put(cursor.cssName, cursor);
        }
        BY_NAME = Collections.unmodifiableMap(map);
    }

    /** The CSS / OSC 22 wire name for this cursor shape. */
    private final String cssName;

    /**
     * Creates a mouse cursor enum constant with the given CSS/OSC 22 name.
     *
     * @param cssName the CSS and OSC 22 cursor shape name
     */
    MouseCursor(String cssName) {
        this.cssName = cssName;
    }

    /**
     * Returns the CSS and OSC 22 wire name for this cursor shape (e.g., {@code "col-resize"}).
     *
     * @return the kebab-case cursor name
     */
    public String cssName() {
        return cssName;
    }

    /**
     * Parses a CSS / OSC 22 cursor name into a {@link MouseCursor}.
     * <p>
     * Matching is case-insensitive and ignores leading and trailing whitespace.
     *
     * @param name the cursor name to parse, may be null
     * @return the matching cursor, or empty if null, blank, or unrecognized
     */
    public static Optional<MouseCursor> fromName(String name) {
        if (name == null) {
            return Optional.empty();
        }
        String normalized = name.trim().toLowerCase(Locale.ROOT);
        if (normalized.isEmpty()) {
            return Optional.empty();
        }
        return Optional.ofNullable(BY_NAME.get(normalized));
    }
}
