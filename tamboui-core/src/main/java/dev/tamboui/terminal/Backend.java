/*
 * Copyright TamboUI Contributors
 * SPDX-License-Identifier: MIT
 */
package dev.tamboui.terminal;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import dev.tamboui.buffer.DiffResult;
import dev.tamboui.layout.Position;
import dev.tamboui.layout.Size;
import dev.tamboui.style.MouseCursor;

/**
 * Backend interface for terminal operations.
 * Implementations handle the actual terminal I/O.
 */
public interface Backend extends AutoCloseable {

    /**
     * Draws the given cell updates to the terminal.
     * <p>
     * This is the primary rendering method. The updates arrive as runs of horizontally
     * adjacent changed cells referencing the buffer that was rendered, so drawing a frame
     * allocates nothing; see {@link DiffResult} for how to iterate them.
     *
     * @param diff the diff result containing the runs of changed cells
     * @throws IOException if drawing fails
     * @see AbstractBackend
     * @see DiffResult
     */
    void draw(DiffResult diff) throws IOException;

    /**
     * Flushes any buffered output to the terminal.
     *
     * @throws IOException if flushing fails
     */
    void flush() throws IOException;

    /**
     * Clears the terminal screen.
     *
     * @throws IOException if clearing fails
     */
    void clear() throws IOException;

    /**
     * Returns the current terminal size.
     *
     * @return the terminal size
     * @throws IOException if the size cannot be determined
     */
    Size size() throws IOException;

    /**
     * Shows the cursor.
     *
     * @throws IOException if showing the cursor fails
     */
    void showCursor() throws IOException;

    /**
     * Hides the cursor.
     *
     * @throws IOException if hiding the cursor fails
     */
    void hideCursor() throws IOException;

    /**
     * Gets the current cursor position.
     *
     * @return the current cursor position
     * @throws IOException if the position cannot be determined
     */
    Position getCursorPosition() throws IOException;

    /**
     * Sets the cursor position.
     *
     * @param position the position to set the cursor to
     * @throws IOException if setting the cursor position fails
     */
    void setCursorPosition(Position position) throws IOException;

    /**
     * Enters the alternate screen buffer.
     *
     * @throws IOException if entering alternate screen fails
     */
    void enterAlternateScreen() throws IOException;

    /**
     * Leaves the alternate screen buffer.
     *
     * @throws IOException if leaving alternate screen fails
     */
    void leaveAlternateScreen() throws IOException;

    /**
     * Enables raw mode (disables line buffering and echo).
     *
     * @throws IOException if enabling raw mode fails
     */
    void enableRawMode() throws IOException;

    /**
     * Disables raw mode.
     *
     * @throws IOException if disabling raw mode fails
     */
    void disableRawMode() throws IOException;

    /**
     * Enables mouse capture.
     *
     * @throws IOException if enabling mouse capture fails
     */
    default void enableMouseCapture() throws IOException {
        // Optional: not all backends support mouse
    }

    /**
     * Enables mouse capture, optionally including bare motion (hover) events.
     * <p>
     * When {@code motion} is {@code true}, the backend additionally requests
     * any-event tracking (DECSET 1003) so the terminal reports mouse motion with
     * no button held, surfaced as {@code MouseEventKind.MOVE}.
     * Backends that do not support motion tracking fall back to plain mouse capture.
     *
     * @param motion whether to also capture bare motion (hover) events
     * @throws IOException if enabling mouse capture fails
     */
    default void enableMouseCapture(boolean motion) throws IOException {
        enableMouseCapture();
    }

    /**
     * Disables mouse capture.
     *
     * @throws IOException if disabling mouse capture fails
     */
    default void disableMouseCapture() throws IOException {
        // Optional: not all backends support mouse
    }

    /** Mode 2026 Begin Synchronized Update escape sequence. */
    String MODE_2026_BSU = "\033[?2026h";
    /** Mode 2026 End Synchronized Update escape sequence. */
    String MODE_2026_ESU = "\033[?2026l";

    /**
     * Begins a synchronized update (Mode 2026 BSU).
     * <p>
     * When supported, the terminal buffers all subsequent output until
     * {@link #endSynchronizedUpdate()} is called, then renders everything
     * in a single frame. This prevents screen tearing during redraws.
     * <p>
     * Terminals that do not support Mode 2026 safely ignore the escape sequence.
     *
     * @throws IOException if the operation fails
     */
    default void beginSynchronizedUpdate() throws IOException {
        // Optional: not all backends support synchronized output
    }

    /**
     * Ends a synchronized update (Mode 2026 ESU).
     * <p>
     * The terminal renders all buffered output since the last
     * {@link #beginSynchronizedUpdate()} call as a single atomic frame.
     * <p>
     * Must be called in a {@code finally} block to avoid leaving the
     * terminal in a stuck buffering state.
     *
     * @throws IOException if the operation fails
     */
    default void endSynchronizedUpdate() throws IOException {
        // Optional: not all backends support synchronized output
    }

    /**
     * Enables bracketed paste mode ({@code ESC[?2004h}).
     * <p>
     * When active, pasted text is wrapped with {@code ESC[200~} / {@code ESC[201~}
     * markers so the event parser can deliver the full paste as a single
     * {@code PasteEvent} instead of individual key events.
     *
     * @throws IOException if writing to the terminal fails
     */
    default void enableBracketedPaste() throws IOException {
        writeRaw("\033[?2004h");
    }

    /**
     * Disables bracketed paste mode ({@code ESC[?2004l}).
     *
     * @throws IOException if writing to the terminal fails
     */
    default void disableBracketedPaste() throws IOException {
        writeRaw("\033[?2004l");
    }

    /**
     * Enables Kitty keyboard enhancement flags on the terminal.
     * <p>
     * When supported, enables progressive keyboard enhancements such as disambiguation
     * of escape codes, alternate keys, event types, etc. Implementations use the Kitty
     * keyboard protocol's push operation on the wire so that any flags a parent process
     * had set are preserved and restored by the matching {@link #disableKeyboardProtocol()}.
     * <p>
     * Calling this with {@link KeyboardProtocol#LEGACY} or a {@code null} protocol is a no-op
     * and returns {@code false}; callers can use the return value to decide whether a matching
     * {@link #disableKeyboardProtocol()} is required on cleanup.
     * <p>
     * If the backend does not support {@link #writeRaw(byte[]) raw output}, the default
     * implementation falls back to {@link KeyboardProtocol#LEGACY} and returns {@code false},
     * just as a terminal that does not implement the protocol ignores the push sequence.
     *
     * @param protocol the keyboard protocol mode
     * @return {@code true} if the protocol was enabled and a matching
     *         {@link #disableKeyboardProtocol()} should be issued on cleanup;
     *         {@code false} if the call was a no-op
     * @throws IOException if writing to the terminal fails
     * @see KeyboardProtocol
     * @see KittyKeyboardSupport
     */
    default boolean enableKeyboardProtocol(KeyboardProtocol protocol) throws IOException {
        if (protocol != null && protocol != KeyboardProtocol.LEGACY && protocol.flags() > 0) {
            try {
                writeRaw(KittyKeyboardSupport.pushSequence(protocol.flags()));
            } catch (UnsupportedOperationException e) {
                return false;
            }
            flush();
            return true;
        }
        return false;
    }

    /**
     * Disables Kitty keyboard enhancement flags on the terminal.
     * <p>
     * Implementations use the Kitty keyboard protocol's pop operation on the wire so that
     * any flags a parent process had set before {@link #enableKeyboardProtocol(KeyboardProtocol)}
     * are restored.
     *
     * @throws IOException if writing to the terminal fails
     * @see KeyboardProtocol
     * @see KittyKeyboardSupport
     */
    default void disableKeyboardProtocol() throws IOException {
        writeRaw(KittyKeyboardSupport.popSequence());
        flush();
    }

    /**
     * Scrolls the screen up by the given number of lines.
     *
     * @param lines the number of lines to scroll up
     * @throws IOException if scrolling fails
     */
    default void scrollUp(int lines) throws IOException {
        // Optional
    }

    /**
     * Scrolls the screen down by the given number of lines.
     *
     * @param lines the number of lines to scroll down
     * @throws IOException if scrolling fails
     */
    default void scrollDown(int lines) throws IOException {
        // Optional
    }

    /**
     * Writes raw bytes directly to the terminal output.
     * <p>
     * This is used for native image protocols (Sixel, Kitty, iTerm2) that
     * require sending escape sequences with binary data, and by the default
     * implementations of many other methods of this interface (bracketed paste,
     * keyboard protocol, cursor movement, line insertion, window title).
     * <p>
     * The default implementation throws {@link UnsupportedOperationException}.
     * A backend without raw output has limited use, so implementations are
     * strongly encouraged to override this method; a backend that cannot reach
     * a real terminal (a headless or test backend) should at least accept and
     * discard the data rather than throw.
     *
     * @param data the raw bytes to write
     * @throws IOException if writing fails
     * @throws UnsupportedOperationException if the backend does not support raw output
     */
    default void writeRaw(byte[] data) throws IOException {
        // Optional: not all backends support raw output
        throw new UnsupportedOperationException("Raw output not supported by this backend");
    }

    /**
     * Writes a raw string directly to the terminal output.
     * <p>
     * This is a convenience method for protocols that work with ASCII escape sequences.
     *
     * @param data the string to write
     * @throws IOException if writing fails
     */
    default void writeRaw(String data) throws IOException {
        writeRaw(data.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Writes a CharSequence directly to the terminal output.
     * The default implementation converts to String.
     *
     * @param data the CharSequence to write
     * @throws IOException if writing fails
     */
    default void writeRaw(CharSequence data) throws IOException {
        writeRaw(data.toString());
    }

    /**
     * Registers a handler to be called when the terminal is resized.
     *
     * @param handler the handler to call on resize
     */
    void onResize(Runnable handler);

    /**
     * Reads a single character from the terminal input with timeout.
     *
     * @param timeoutMs timeout in milliseconds
     * @return the character read, -1 for EOF, or -2 for timeout
     * @throws IOException if an I/O error occurs
     */
    int read(int timeoutMs) throws IOException;

    /**
     * Peeks at the next character without consuming it.
     *
     * @param timeoutMs timeout in milliseconds
     * @return the character peeked, -1 for EOF, or -2 for timeout
     * @throws IOException if an I/O error occurs
     */
    int peek(int timeoutMs) throws IOException;

    /**
     * Inserts N lines at the current cursor position, pushing existing lines down.
     * The cursor position does not change.
     *
     * @param n the number of lines to insert
     * @throws IOException if the operation fails
     */
    default void insertLines(int n) throws IOException {
        if (n <= 0) {
            return;
        }
        writeRaw("\u001b[" + n + "L");
    }

    /**
     * Deletes N lines at the current cursor position, pulling lines below up.
     * The cursor position does not change.
     *
     * @param n the number of lines to delete
     * @throws IOException if the operation fails
     */
    default void deleteLines(int n) throws IOException {
        if (n <= 0) {
            return;
        }
        writeRaw("\u001b[" + n + "M");
    }

    /**
     * Moves the cursor up by N lines. If the cursor is already at the top,
     * this has no effect.
     *
     * @param n the number of lines to move up
     * @throws IOException if the operation fails
     */
    default void moveCursorUp(int n) throws IOException {
        if (n <= 0) {
            return;
        }
        writeRaw("\u001b[" + n + "A");
    }

    /**
     * Moves the cursor down by N lines. If the cursor is already at the bottom,
     * this has no effect.
     *
     * @param n the number of lines to move down
     * @throws IOException if the operation fails
     */
    default void moveCursorDown(int n) throws IOException {
        if (n <= 0) {
            return;
        }
        writeRaw("\u001b[" + n + "B");
    }

    /**
     * Moves the cursor right by N columns. If the cursor is already at the
     * rightmost position, this has no effect.
     *
     * @param n the number of columns to move right
     * @throws IOException if the operation fails
     */
    default void moveCursorRight(int n) throws IOException {
        if (n <= 0) {
            return;
        }
        writeRaw("\u001b[" + n + "C");
    }

    /**
     * Moves the cursor left by N columns. If the cursor is already at the
     * leftmost position, this has no effect.
     *
     * @param n the number of columns to move left
     * @throws IOException if the operation fails
     */
    default void moveCursorLeft(int n) throws IOException {
        if (n <= 0) {
            return;
        }
        writeRaw("\u001b[" + n + "D");
    }

    /**
     * Erases from the cursor to the end of the line.
     * The cursor position does not change.
     *
     * @throws IOException if the operation fails
     */
    default void eraseToEndOfLine() throws IOException {
        writeRaw("\u001b[K");
    }

    /**
     * Sets the terminal window title.
     * <p>
     * Uses the OSC 2 escape sequence ({@code ESC]2;title BEL}).
     *
     * @param title the window title to set
     * @throws IOException if the operation fails
     */
    default void setWindowTitle(String title) throws IOException {
        writeRaw(AnsiStringBuilder.windowTitle(title));
    }

    /**
     * Saves the current window title on the terminal's title stack.
     * <p>
     * Uses the XTWINOPS sequence ({@code CSI 22;2t}). Terminals without
     * title-stack support ignore this sequence.
     *
     * @throws IOException if the operation fails
     */
    default void saveWindowTitle() throws IOException {
        writeRaw(AnsiStringBuilder.saveWindowTitle());
    }

    /**
     * Restores the window title previously saved with {@link #saveWindowTitle()}.
     * <p>
     * Uses the XTWINOPS sequence ({@code CSI 23;2t}). Terminals without
     * title-stack support ignore this sequence.
     *
     * @throws IOException if the operation fails
     */
    default void restoreWindowTitle() throws IOException {
        writeRaw(AnsiStringBuilder.restoreWindowTitle());
    }

    /**
     * Sets the mouse pointer cursor shape on the terminal.
     * <p>
     * Uses the OSC 22 escape sequence ({@code ESC]22;<name> ST}). Terminals that
     * do not support OSC 22 safely ignore the sequence. Passing {@code null}
     * delegates to {@link #resetMouseCursor()}.
     *
     * @param cursor the mouse cursor shape to set, or {@code null} to reset
     * @throws IOException if the operation fails
     * @see MouseCursor
     */
    default void setMouseCursor(MouseCursor cursor) throws IOException {
        if (cursor == null) {
            resetMouseCursor();
        } else {
            writeRaw(AnsiStringBuilder.mouseCursor(cursor));
        }
    }

    /**
     * Resets the mouse pointer cursor shape to the terminal's default cursor.
     * <p>
     * Uses the OSC 22 reset escape sequence ({@code ESC]22; ST}). Terminals that
     * do not support OSC 22 safely ignore the sequence.
     *
     * @throws IOException if the operation fails
     */
    default void resetMouseCursor() throws IOException {
        writeRaw(AnsiStringBuilder.resetMouseCursor());
    }

    /**
     * Moves the cursor to the beginning of the current line (carriage return).
     *
     * @throws IOException if the operation fails
     */
    default void carriageReturn() throws IOException {
        writeRaw("\r");
    }

    /**
     * Closes this backend and releases any resources.
     *
     * @throws IOException if closing fails
     */
    @Override
    void close() throws IOException;
}
