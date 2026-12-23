/*
 * Copyright TamboUI Contributors
 * SPDX-License-Identifier: MIT
 */
package dev.tamboui.tui;

/** Coordinate policy for captured SGR mouse events. Cell coordinates remain available in all modes. */
public enum MouseCoordinates {
    /** Use cell coordinates without querying the terminal (default). */
    CELL,
    /** Request pixel reports when supported and cell dimensions are known. */
    AUTO,
    /** Require pixel reports, failing startup if they cannot be negotiated. */
    PIXEL
}
