/*
 * Copyright TamboUI Contributors
 * SPDX-License-Identifier: MIT
 */
package dev.tamboui.terminal;

import java.io.IOException;

import dev.tamboui.buffer.Cell;
import dev.tamboui.buffer.DiffResult;
import dev.tamboui.error.RuntimeIOException;
import dev.tamboui.layout.Position;
import dev.tamboui.text.CharWidth;

/**
 * Base class for terminal backends that produce ANSI output.
 * <p>
 * Provides final implementation of {@link #draw(DiffResult)} and
 * {@link #setCursorPosition(Position)} so that all concrete backends
 * share a single, consistent rendering path through {@link AnsiCellWriter}.
 * <p>
 * Subclasses must implement the raw I/O primitives ({@link #writeRaw(String)},
 * {@link #flush()}, etc.) but cannot override the drawing or cursor-positioning
 * logic.
 *
 * @see AnsiCellWriter
 */
public abstract class AbstractBackend implements Backend {

    private static final String AUTOWRAP_OFF = "\u001b[?7l";
    private static final String AUTOWRAP_ON = "\u001b[?7h";

    /** Reusable buffer for cursor escape sequences – avoids per-call allocation. */
    private final StringBuilder cursorBuf = new StringBuilder(16);

    /**
     * Creates a new abstract backend.
     */
    protected AbstractBackend() {
    }

    /**
     * Draws the given cell updates to the terminal.
     * <p>
     * Iterates the runs of horizontally adjacent changed cells in {@link DiffResult},
     * positions the cursor once per run, and writes the run's cells using
     * {@link AnsiCellWriter}. Because a run never crosses a row, the terminal's own
     * cursor advance carries the writer through the run.
     * <p>
     * The exception is an emoji sequence that terminals do not agree on the width of. The
     * cursor is moved explicitly after it, and the cells it may have been drawn over are
     * written again, even if they did not change.
     * <p>
     * Cursor moves use the field-level {@code cursorBuf} StringBuilder and
     * {@link #writeRaw(CharSequence)} to avoid a {@code toString()} allocation.
     * <p>
     * Output is sent via {@link #writeRaw(CharSequence)}.
     *
     * @param diff the diff result containing the runs of changed cells
     * @throws IOException if drawing fails
     */
    @Override
    public final void draw(DiffResult diff) throws IOException {
        try (AnsiCellWriter cellWriter = new AnsiCellWriter(s -> {
            try {
                writeRaw(s);
            } catch (IOException e) {
                throw new RuntimeIOException("Failed to write cell data", e);
            }
        })) {
            // One cursor move per run of adjacent changed cells on a row; the terminal
            // auto-advances inside the run (2-wide chars advance by two, their
            // CONTINUATION cells are skipped by the writer).
            for (int r = 0, n = diff.runCount(); r < n; r++) {
                int p = diff.runStart(r);
                int end = p + diff.runLength(r);
                // A run may start on a CONTINUATION whose wide char is unchanged: nothing to
                // draw there, position on the first real cell instead.
                while (p < end && diff.cellAt(p).isContinuation()) {
                    p++;
                }
                if (p == end) {
                    continue;
                }
                moveTo(diff.xOf(p), diff.yOf(p));
                int rowEnd = diff.rowEnd(p);
                while (p < end) {
                    Cell cell = diff.cellAt(p);
                    int reach = uncertainReach(cell.symbol());
                    if (reach == 0) {
                        cellWriter.writeCell(cell);
                        p++;
                        continue;
                    }
                    int next = p + 1;
                    while (next < rowEnd && diff.cellAt(next).isContinuation()) {
                        next++;
                    }
                    // Blank the cells first: the terminal may advance less than they span.
                    Cell blank = new Cell(" ", cell.style());
                    for (int i = p; i < next; i++) {
                        cellWriter.writeCell(blank);
                    }
                    moveTo(diff.xOf(p), diff.yOf(p));
                    // It may also advance more: do not let it wrap onto the next row.
                    boolean mayWrap = p + reach > rowEnd;
                    if (mayWrap) {
                        writeRaw(AUTOWRAP_OFF);
                    }
                    cellWriter.writeCell(cell);
                    if (mayWrap) {
                        writeRaw(AUTOWRAP_ON);
                    }
                    // Repaint what it may have drawn over, changed or not.
                    end = Math.max(end, Math.min(p + reach, rowEnd));
                    if (next < end) {
                        moveTo(diff.xOf(next), diff.yOf(next));
                    }
                    p = next;
                }
            }
        }
    }

    private void moveTo(int x, int y) throws IOException {
        // ANSI CUP: \e[row;colH  (1-based)
        cursorBuf.setLength(0);
        cursorBuf.append("\u001b[").append(y + 1).append(';').append(x + 1).append('H');
        writeRaw(cursorBuf);
    }

    /**
     * Returns 0 if every terminal advances the cursor by the width of {@code symbol}, otherwise
     * the most columns a terminal may advance.
     * <p>
     * Terminals disagree on emoji sequences. For a family of three, one that clusters graphemes
     * advances 2 columns and one that adds up code points, such as VTE, advances 6. The latter
     * also ignores VS16, so a keyboard followed by VS16 advances 1 instead of 2.
     */
    private static int uncertainReach(String symbol) {
        int length = symbol.length();
        if (length < 2) {
            return 0;
        }
        int reach = 0;
        boolean uncertain = false;
        for (int i = 0; i < length; ) {
            int codePoint = symbol.codePointAt(i);
            i += Character.charCount(codePoint);
            if (codePoint >= 0x1F3FB && codePoint <= 0x1F3FF) {
                // A skin tone is a wide emoji of its own where it is not merged into its base.
                reach += 2;
                uncertain |= i > 2;
            } else if (codePoint == 0xFE0F) {
                reach++;
                uncertain = true;
            } else {
                int width = CharWidth.of(codePoint);
                uncertain |= reach > 0 && width > 0;
                reach += width;
            }
        }
        return uncertain ? reach : 0;
    }

    /**
     * Sets the cursor to the given position and flushes.
     *
     * @param position the position to set the cursor to
     * @throws IOException if the operation fails
     */
    @Override
    public final void setCursorPosition(Position position) throws IOException {
        // ANSI uses 1-based coordinates
        writeRaw("\u001b[" + (position.y() + 1) + ";" + (position.x() + 1) + "H");
        flush();
    }
}
