/*
 * Copyright TamboUI Contributors
 * SPDX-License-Identifier: MIT
 */
package dev.tamboui.tui;

import java.io.IOException;

import dev.tamboui.layout.Size;
import dev.tamboui.terminal.Backend;
import dev.tamboui.terminal.TerminalProbe;
import dev.tamboui.tui.event.EventParser;

final class MouseCapture {
    private final Backend backend;
    private boolean captured;
    private boolean resetPixels;
    private boolean inBandResize;
    private boolean resetResize;
    private EventParser parser = new EventParser(Size.ZERO, false, false);
    private Size initialCellSize = Size.ZERO;
    private boolean pixels;
    private String version = "";
    private boolean zeroBased;

    MouseCapture(Backend backend) {
        this.backend = backend;
    }

    void enable(TuiConfig config, TerminalProbe input) throws IOException {
        if (config.mouseCoordinates() != MouseCoordinates.CELL) {
            input.query(200);
            version = input.terminalVersion();
            // Kitty and Ghostty count pixels from zero rather than xterm's one.
            zeroBased = version.startsWith("kitty(") || version.startsWith("ghostty ");
            initialCellSize = new Size(input.cellWidth(), input.cellHeight());
            pixels = input.mode(1016) == TerminalProbe.Status.SUPPORTED && !initialCellSize.isEmpty();
            if (!pixels && config.mouseCoordinates() == MouseCoordinates.PIXEL) {
                throw new IOException("Pixel mouse reporting requires mode 1016 and a known cell size");
            }
        }
        captured = true;
        backend.enableMouseCapture(config.mouseMotion());
        inBandResize = pixels && input.mode(2048) == TerminalProbe.Status.SUPPORTED;
        if (pixels) {
            parser = new EventParser(initialCellSize, zeroBased, inBandResize);
        }
        if (inBandResize && !input.isSet(2048)) {
            resetResize = true;
            backend.writeRaw("\033[?2048h");
        }
        if (pixels && !input.isSet(1016)) {
            resetPixels = true;
            backend.writeRaw("\033[?1016h");
        }
        if (resetPixels || resetResize) {
            backend.flush();
        }
    }

    Size cellSize() {
        return pixels ? parser.pixelGrid() : initialCellSize;
    }

    boolean needsSizeQuery() {
        return pixels && !inBandResize;
    }

    void refreshCellSize() throws IOException {
        backend.writeRaw("\033[16t");
        backend.flush();
    }

    String description() {
        if (!captured) {
            return "Mouse off";
        }
        String terminal = version.isEmpty() ? "Unknown terminal" : version;
        Size cellSize = cellSize();
        String geometry = cellSize.isEmpty() ? "" : " | " + cellSize.width() + "x" + cellSize.height() + " px/cell";
        String mode = pixels ? " | 1016 origin " + (zeroBased ? 0 : 1) : " | cells";
        return terminal + geometry + mode + (inBandResize ? " | 2048" : "");
    }

    EventParser parser() {
        return parser;
    }

    void disable() throws IOException {
        try {
            if (resetPixels || resetResize) {
                backend.writeRaw((resetPixels ? "\033[?1016l" : "") + (resetResize ? "\033[?2048l" : ""));
                backend.flush();
            }
        } finally {
            if (captured) {
                backend.disableMouseCapture();
            }
        }
    }
}
