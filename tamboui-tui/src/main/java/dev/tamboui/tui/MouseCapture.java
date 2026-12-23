/*
 * Copyright TamboUI Contributors
 * SPDX-License-Identifier: MIT
 */
package dev.tamboui.tui;

import java.io.IOException;

import dev.tamboui.layout.Size;
import dev.tamboui.terminal.Backend;
import dev.tamboui.terminal.TerminalProbe;

final class MouseCapture {
    private final Backend backend;
    private boolean captured;
    private boolean resetPixels;
    private Size cellSize = Size.ZERO;
    private boolean pixels;

    MouseCapture(Backend backend) {
        this.backend = backend;
    }

    void enable(TuiConfig config, TerminalProbe input) throws IOException {
        if (config.mouseCoordinates() != MouseCoordinates.CELL) {
            input.query(200);
            cellSize = new Size(input.cellWidth(), input.cellHeight());
            pixels = input.mode(1016) == TerminalProbe.Status.SUPPORTED && !cellSize.isEmpty();
            if (!pixels && config.mouseCoordinates() == MouseCoordinates.PIXEL) {
                throw new IOException("Pixel mouse reporting requires mode 1016 and a known cell size");
            }
        }
        captured = true;
        backend.enableMouseCapture(config.mouseMotion());
        if (pixels && !input.isSet(1016)) {
            resetPixels = true;
            backend.writeRaw("\033[?1016h");
            backend.flush();
        }
    }

    Size cellSize() {
        return cellSize;
    }

    Size pixelGrid() {
        return pixels ? cellSize : Size.ZERO;
    }

    void disable() throws IOException {
        try {
            if (resetPixels) {
                backend.writeRaw("\033[?1016l");
                backend.flush();
            }
        } finally {
            if (captured) {
                backend.disableMouseCapture();
            }
        }
    }
}
