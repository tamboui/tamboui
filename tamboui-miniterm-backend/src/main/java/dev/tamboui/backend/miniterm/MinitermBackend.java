/*
 * Copyright TamboUI Contributors
 * SPDX-License-Identifier: MIT
 */
package dev.tamboui.backend.miniterm;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

import org.codejive.miniterm.Terminal;

import dev.tamboui.layout.Position;
import dev.tamboui.layout.Size;
import dev.tamboui.terminal.AbstractBackend;
import dev.tamboui.terminal.Mode2027Support;

/**
 * Terminal backend implementation using
 * <a href="https://github.com/codejive/java-miniterm">miniterm</a>.
 * <p>
 * miniterm is a minimal terminal access library without dependencies of its own. It comes in
 * two artifacts with the same API: {@code org.codejive.miniterm:miniterm} (Java 8+, used by
 * default) and {@code org.codejive.miniterm:miniterm-ffm} (Java 22+, Foreign Function and Memory
 * API). On the class path either one can be used, by replacing the first with the second.
 * <p>
 * Supports Unix-like systems (Linux and macOS) and Windows.
 */
public class MinitermBackend extends AbstractBackend {

    private static final String CSI = "\033[";

    private final Terminal terminal;
    private final CodePointReader input;
    private final Charset charset;
    private final StringBuilder text;
    private final ByteArrayOutputStream bytes;
    private final AtomicReference<Size> size = new AtomicReference<>();
    private volatile Runnable resizeHandler;
    private boolean inAlternateScreen;
    private boolean mouseEnabled;
    private boolean mode2027Enabled;
    private int peeked = -2;

    /**
     * Creates a new miniterm backend on the controlling terminal of the process.
     *
     * @throws IOException if the terminal cannot be opened
     */
    public MinitermBackend() throws IOException {
        this(Terminal.create(), isWindows() ? CodePointReader.Encoding.UTF_16 : null);
    }

    MinitermBackend(Terminal terminal, CodePointReader.Encoding inputEncoding) {
        this.terminal = Objects.requireNonNull(terminal, "terminal");
        this.charset = terminal.charset();
        CodePointReader.Encoding encoding = inputEncoding != null ? inputEncoding
                : StandardCharsets.UTF_8.equals(charset) ? CodePointReader.Encoding.UTF_8
                : CodePointReader.Encoding.SINGLE_BYTE;
        this.input = new CodePointReader(terminal::read, encoding);
        this.text = new StringBuilder();
        this.bytes = new ByteArrayOutputStream();
        terminal.onResize(newSize -> {
            size.set(new Size(newSize.width, newSize.height));
            Runnable handler = resizeHandler;
            if (handler != null) {
                handler.run();
            }
        });
    }

    private static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("windows");
    }

    @Override
    public void flush() throws IOException {
        if (bytes.size() == 0) {
            if (text.length() > 0) {
                terminal.write(text.toString().getBytes(charset));
                text.setLength(0);
            }
            return;
        }
        moveTextToBytes();
        terminal.write(bytes.toByteArray());
        bytes.reset();
    }

    private void moveTextToBytes() {
        if (text.length() > 0) {
            byte[] encoded = text.toString().getBytes(charset);
            bytes.write(encoded, 0, encoded.length);
            text.setLength(0);
        }
    }

    @Override
    public void clear() throws IOException {
        text.append(CSI).append("2J");
        text.append(CSI).append('H');
        flush();
    }

    /**
     * Returns the terminal size.
     * <p>
     * The size is queried once and then kept up to date by the resize notifications of the
     * terminal: it is read for every frame, and miniterm runs {@code stty} to query it on Unix.
     *
     * @return the terminal size
     * @throws IOException if the size cannot be determined
     */
    @Override
    public Size size() throws IOException {
        Size known = size.get();
        if (known != null) {
            return known;
        }
        Terminal.Size queried = terminal.size();
        Size result = new Size(queried.width, queried.height);
        // A resize notification that arrived meanwhile carries the newer size
        return size.compareAndSet(null, result) ? result : size.get();
    }

    @Override
    public void showCursor() throws IOException {
        text.append(CSI).append("?25h");
        flush();
    }

    @Override
    public void hideCursor() throws IOException {
        text.append(CSI).append("?25l");
        flush();
    }

    @Override
    public Position getCursorPosition() throws IOException {
        return Position.ORIGIN;
    }

    @Override
    public void enterAlternateScreen() throws IOException {
        text.append(CSI).append("?1049h");
        flush();
        inAlternateScreen = true;
    }

    @Override
    public void leaveAlternateScreen() throws IOException {
        text.append(CSI).append("?1049l");
        flush();
        inAlternateScreen = false;
    }

    @Override
    public void enableRawMode() throws IOException {
        terminal.enableRawMode();
        // Terminals without grapheme cluster mode ignore the sequence; no DECRQM query (#409)
        Mode2027Support.enable(this);
        mode2027Enabled = true;
    }

    @Override
    public void disableRawMode() throws IOException {
        if (mode2027Enabled) {
            Mode2027Support.disable(this);
            mode2027Enabled = false;
        }
        terminal.disableRawMode();
    }

    @Override
    public void enableMouseCapture() throws IOException {
        enableMouseCapture(false);
    }

    @Override
    public void enableMouseCapture(boolean motion) throws IOException {
        text.append(CSI).append("?1000h");
        text.append(CSI).append("?1002h");
        if (motion) {
            text.append(CSI).append("?1003h");
        }
        text.append(CSI).append("?1015h");
        text.append(CSI).append("?1006h");
        flush();
        mouseEnabled = true;
    }

    @Override
    public void disableMouseCapture() throws IOException {
        text.append(CSI).append("?1006l");
        text.append(CSI).append("?1015l");
        // Cleared even if never enabled: when it was, the terminal keeps streaming motion after exit
        text.append(CSI).append("?1003l");
        text.append(CSI).append("?1002l");
        text.append(CSI).append("?1000l");
        flush();
        mouseEnabled = false;
    }

    @Override
    public void beginSynchronizedUpdate() throws IOException {
        text.append(MODE_2026_BSU);
    }

    @Override
    public void endSynchronizedUpdate() throws IOException {
        text.append(MODE_2026_ESU);
    }

    @Override
    public void scrollUp(int lines) throws IOException {
        text.append(CSI).append(lines).append('S');
        flush();
    }

    @Override
    public void scrollDown(int lines) throws IOException {
        text.append(CSI).append(lines).append('T');
        flush();
    }

    @Override
    public void insertLines(int n) throws IOException {
        if (n > 0) {
            text.append(CSI).append(n).append('L');
        }
    }

    @Override
    public void deleteLines(int n) throws IOException {
        if (n > 0) {
            text.append(CSI).append(n).append('M');
        }
    }

    @Override
    public void moveCursorUp(int n) throws IOException {
        if (n > 0) {
            text.append(CSI).append(n).append('A');
        }
    }

    @Override
    public void moveCursorDown(int n) throws IOException {
        if (n > 0) {
            text.append(CSI).append(n).append('B');
        }
    }

    @Override
    public void moveCursorRight(int n) throws IOException {
        if (n > 0) {
            text.append(CSI).append(n).append('C');
        }
    }

    @Override
    public void moveCursorLeft(int n) throws IOException {
        if (n > 0) {
            text.append(CSI).append(n).append('D');
        }
    }

    @Override
    public void eraseToEndOfLine() throws IOException {
        text.append(CSI).append('K');
    }

    @Override
    public void carriageReturn() throws IOException {
        text.append('\r');
    }

    @Override
    public void writeRaw(byte[] data) throws IOException {
        moveTextToBytes();
        bytes.write(data, 0, data.length);
    }

    @Override
    public void writeRaw(String data) throws IOException {
        text.append(data);
    }

    @Override
    public void writeRaw(CharSequence data) throws IOException {
        text.append(data);
    }

    @Override
    public void onResize(Runnable handler) {
        this.resizeHandler = handler;
    }

    @Override
    public int read(int timeoutMs) throws IOException {
        if (peeked != -2) {
            int c = peeked;
            peeked = -2;
            return c;
        }
        return input.read(timeoutMs);
    }

    @Override
    public int peek(int timeoutMs) throws IOException {
        if (peeked == -2) {
            peeked = input.read(timeoutMs);
        }
        return peeked;
    }

    @Override
    public void close() throws IOException {
        try {
            text.append(CSI).append("0m");
            if (mouseEnabled) {
                disableMouseCapture();
            }
            if (inAlternateScreen) {
                leaveAlternateScreen();
            }
            showCursor();
            // Turns Mode 2027 off too: TuiRunner closes the backend without disabling raw mode first
            disableRawMode();
            flush();
        } finally {
            terminal.close();
        }
    }
}
