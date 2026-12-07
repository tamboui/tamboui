/*
 * Copyright TamboUI Contributors
 * SPDX-License-Identifier: MIT
 */
package dev.tamboui.backend.miniterm;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;

import org.codejive.miniterm.Terminal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import dev.tamboui.layout.Size;

import static org.assertj.core.api.Assertions.assertThat;

class MinitermBackendTest {

    private static final String MODE_2027_OFF = "\u001b[?2027l";

    @Test
    @DisplayName("close() turns grapheme cluster mode (2027) off before the terminal modes are restored")
    void closeTurnsMode2027Off() throws IOException {
        FakeTerminal terminal = new FakeTerminal(StandardCharsets.UTF_8);
        MinitermBackend backend = new MinitermBackend(terminal, null);
        backend.enableRawMode();
        backend.enterAlternateScreen();

        backend.close();

        String output = terminal.output();
        assertThat(output).contains(MODE_2027_OFF, "\u001b[?1049l", "\u001b[?25h");
        assertThat(output.indexOf(MODE_2027_OFF)).isLessThan(output.indexOf(FakeTerminal.MODES_RESTORED));
        assertThat(terminal.closed).isTrue();
    }

    @Test
    @DisplayName("Output is buffered until flush, text and raw bytes kept in order")
    void buffersOutputInOrder() throws IOException {
        FakeTerminal terminal = new FakeTerminal(StandardCharsets.UTF_8);
        MinitermBackend backend = new MinitermBackend(terminal, null);

        backend.writeRaw("世");
        backend.writeRaw(new byte[] {'|', (byte) 0xFF, '|'});
        backend.writeRaw(new StringBuilder("🇫🇷"));
        assertThat(terminal.bytes.size()).isZero();

        backend.flush();

        ByteArrayOutputStream expected = new ByteArrayOutputStream();
        byte[] cjk = "世".getBytes(StandardCharsets.UTF_8);
        expected.write(cjk, 0, cjk.length);
        expected.write(new byte[] {'|', (byte) 0xFF, '|'}, 0, 3);
        byte[] flag = "🇫🇷".getBytes(StandardCharsets.UTF_8);
        expected.write(flag, 0, flag.length);
        assertThat(terminal.bytes.toByteArray()).isEqualTo(expected.toByteArray());
    }

    @Test
    @DisplayName("Text is encoded with the charset of the terminal")
    void encodesWithTerminalCharset() throws IOException {
        FakeTerminal terminal = new FakeTerminal(StandardCharsets.ISO_8859_1);
        MinitermBackend backend = new MinitermBackend(terminal, null);

        backend.writeRaw("é");
        backend.flush();

        assertThat(terminal.bytes.toByteArray()).containsExactly((byte) 0xE9);
    }

    @Test
    @DisplayName("read and peek return code points decoded from the UTF-8 bytes of the terminal")
    void readsCodePoints() throws IOException {
        String zwj = "👩‍💻";
        FakeTerminal terminal = new FakeTerminal(StandardCharsets.UTF_8);
        terminal.type("世" + zwj);
        MinitermBackend backend = new MinitermBackend(terminal, null);

        assertThat(backend.peek(0)).isEqualTo('世');
        assertThat(backend.read(0)).isEqualTo('世');
        assertThat(backend.read(0)).isEqualTo(0x1F469);
        assertThat(backend.read(0)).isEqualTo(0x200D);
        assertThat(backend.peek(0)).isEqualTo(0x1F4BB);
        assertThat(backend.read(0)).isEqualTo(0x1F4BB);
        assertThat(backend.read(0)).isEqualTo(-2);
    }

    @Test
    @DisplayName("Bytes from a single-byte charset terminal are passed through")
    void readsSingleByteCharset() throws IOException {
        FakeTerminal terminal = new FakeTerminal(StandardCharsets.ISO_8859_1);
        terminal.input.add(0xE9);
        MinitermBackend backend = new MinitermBackend(terminal, null);

        assertThat(backend.read(0)).isEqualTo(0xE9);
    }

    @Test
    @DisplayName("A resize of the terminal runs the resize handler")
    void forwardsResize() throws IOException {
        FakeTerminal terminal = new FakeTerminal(StandardCharsets.UTF_8);
        MinitermBackend backend = new MinitermBackend(terminal, null);
        int[] calls = new int[1];
        backend.onResize(() -> calls[0]++);

        terminal.resizeHandler.accept(new Terminal.Size(100, 40));

        assertThat(calls[0]).isEqualTo(1);
    }

    @Test
    @DisplayName("The size is queried once and then taken from the resize notifications")
    void cachesSize() throws IOException {
        FakeTerminal terminal = new FakeTerminal(StandardCharsets.UTF_8);
        MinitermBackend backend = new MinitermBackend(terminal, null);

        assertThat(backend.size()).isEqualTo(new Size(80, 24));
        assertThat(backend.size()).isEqualTo(new Size(80, 24));
        assertThat(terminal.sizeQueries).isEqualTo(1);

        terminal.resizeHandler.accept(new Terminal.Size(100, 40));

        assertThat(backend.size()).isEqualTo(new Size(100, 40));
        assertThat(terminal.sizeQueries).isEqualTo(1);
    }

    @Test
    @DisplayName("close() turns motion tracking off when mouse capture was enabled with motion")
    void closeDisablesMouseCapture() throws IOException {
        FakeTerminal terminal = new FakeTerminal(StandardCharsets.UTF_8);
        MinitermBackend backend = new MinitermBackend(terminal, null);
        backend.enableMouseCapture(true);
        assertThat(terminal.output()).contains("\u001b[?1003h");

        backend.close();

        assertThat(terminal.output()).contains("\u001b[?1003l", "\u001b[?1000l");
    }

    private static final class FakeTerminal implements Terminal {
        static final String MODES_RESTORED = "<modes restored>";

        final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        final Deque<Integer> input = new ArrayDeque<>();
        final Charset charset;
        Consumer<Size> resizeHandler;
        boolean rawMode;
        boolean closed;
        int sizeQueries;

        FakeTerminal(Charset charset) {
            this.charset = charset;
        }

        void type(String s) {
            for (byte b : s.getBytes(charset)) {
                input.add(b & 0xFF);
            }
        }

        String output() {
            return new String(bytes.toByteArray(), charset);
        }

        @Override
        public void enableRawMode() {
            rawMode = true;
        }

        @Override
        public void disableRawMode() {
            if (rawMode) {
                rawMode = false;
                byte[] marker = MODES_RESTORED.getBytes(charset);
                bytes.write(marker, 0, marker.length);
            }
        }

        @Override
        public Size size() {
            sizeQueries++;
            return new Size(80, 24);
        }

        @Override
        public int read(int timeoutMs) {
            Integer b = input.poll();
            return b == null ? -2 : b;
        }

        @Override
        public int peek(int timeoutMs) {
            Integer b = input.peek();
            return b == null ? -2 : b;
        }

        @Override
        public void write(byte[] data) {
            write(data, 0, data.length);
        }

        @Override
        public void write(byte[] buffer, int offset, int length) {
            bytes.write(buffer, offset, length);
        }

        @Override
        public void write(String s) {
            write(s.getBytes(charset));
        }

        @Override
        public Charset charset() {
            return charset;
        }

        @Override
        public boolean rawModeEnabled() {
            return rawMode;
        }

        @Override
        public void onResize(Consumer<Size> handler) {
            this.resizeHandler = handler;
        }

        @Override
        public void close() {
            closed = true;
        }
    }
}
