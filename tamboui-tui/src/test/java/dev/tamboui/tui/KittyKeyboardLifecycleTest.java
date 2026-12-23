/*
 * Copyright TamboUI Contributors
 * SPDX-License-Identifier: MIT
 */
package dev.tamboui.tui;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import dev.tamboui.terminal.KeyboardProtocol;
import dev.tamboui.terminal.TestBackend;
import dev.tamboui.tui.event.KeyEvent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
class KittyKeyboardLifecycleTest {

    @Test
    void fullChecksActiveFlagsAndReplaysInputAcrossBothQueries() throws Exception {
        TestBackend backend = scripted("a\033[?0u\033[?1cb\033[?31u\033[?1c");
        TuiConfig config = TuiConfig.builder().backend(backend)
                .keyboardProtocol(KeyboardProtocol.FULL).keyboardProtocolNegotiate(true).build();
        try (TuiRunner runner = TuiRunner.create(config.toBuilder().build())) {
            assertThat(runner.reportsKeyReleases()).isTrue();
            assertThat(runner.keyboardFlags()).isEqualTo(31);
            assertThat(((KeyEvent) runner.pollEvent(Duration.ofSeconds(1))).codePoint()).isEqualTo((int) 'a');
            assertThat(((KeyEvent) runner.pollEvent(Duration.ofSeconds(1))).codePoint()).isEqualTo((int) 'b');
        }
        assertThat(backend.rawOutput()).containsSubsequence("\033[?u", "\033[>31u", "\033[?u", "\033[<u");
    }

    @Test
    void noReportMeansNoPushOrPop() throws Exception {
        TestBackend backend = scripted("\033[?1c");
        try (TuiRunner runner = TuiRunner.create(TuiConfig.builder().backend(backend)
                .keyboardProtocolNegotiate(true).build())) {
            assertThat(runner.reportsKeyReleases()).isFalse();
        }
        assertThat(backend.rawOutput()).doesNotContain("\033[>5u", "\033[<u");
    }

    @Test
    void inlineUsesTheConfirmedFlagsNotTheParentOrRequest() {
        TestBackend backend = scripted("\033[?31u\033[?1c\033[?5u\033[?1c");
        InlineTuiConfig config = InlineTuiConfig.builder(3)
                .keyboardProtocol(KeyboardProtocol.FULL).keyboardProtocolNegotiate(true).build();
        try (InlineTuiRunner runner = InlineTuiRunner.create(backend, config.toBuilder().build())) {
            assertThat(runner.keyboardFlags()).isEqualTo(5);
            assertThat(runner.reportsKeyReleases()).isFalse();
        }
    }

    private static TestBackend scripted(String input) {
        return new TestBackend(80, 24) {
            private int index;

            @Override
            public int read(int timeoutMs) throws IOException {
                return index < input.length() ? input.charAt(index++) : super.read(timeoutMs);
            }

            @Override
            public int peek(int timeoutMs) throws IOException {
                return index < input.length() ? input.charAt(index) : super.peek(timeoutMs);
            }
        };
    }

    @Test
    @DisplayName("TuiRunner with AUTO protocol pushes flags 5 on startup and pops on close")
    void tuiRunnerAutoProtocolLifecycle() throws Exception {
        List<String> order = new ArrayList<>();
        TestBackend backend = new TestBackend(80, 24) {
            @Override
            public void enterAlternateScreen() throws IOException {
                super.enterAlternateScreen();
                order.add("enterAlternateScreen");
            }

            @Override
            public void leaveAlternateScreen() throws IOException {
                super.leaveAlternateScreen();
                order.add("leaveAlternateScreen");
            }

            @Override
            public boolean enableKeyboardProtocol(KeyboardProtocol protocol) throws IOException {
                boolean enabled = super.enableKeyboardProtocol(protocol);
                order.add("enableKeyboardProtocol:" + protocol);
                return enabled;
            }

            @Override
            public void disableKeyboardProtocol() throws IOException {
                super.disableKeyboardProtocol();
                order.add("disableKeyboardProtocol");
            }
        };
        TuiConfig config = TuiConfig.builder()
                .backend(backend)
                .keyboardProtocol(KeyboardProtocol.AUTO)
                .pollTimeout(Duration.ofMillis(20))
                .build();

        try (TuiRunner runner = TuiRunner.create(config)) {
            assertThat(runner).isNotNull();
            assertThat(backend.rawOutput()).contains("\033[>5u");
            assertThat(order).containsExactly("enterAlternateScreen", "enableKeyboardProtocol:AUTO");
        }

        // After close: pop sequence must be sent, and must precede leaveAlternateScreen
        assertThat(backend.rawOutput()).contains("\033[<u");
        assertThat(order).containsExactly(
                "enterAlternateScreen",
                "enableKeyboardProtocol:AUTO",
                "disableKeyboardProtocol",
                "leaveAlternateScreen"
        );
    }

    @Test
    @DisplayName("TuiRunner with FULL protocol pushes flags 31 on startup and pops on close")
    void tuiRunnerFullProtocolLifecycle() throws Exception {
        TestBackend backend = new TestBackend(80, 24);
        TuiConfig config = TuiConfig.builder()
                .backend(backend)
                .keyboardProtocol(KeyboardProtocol.FULL)
                .pollTimeout(Duration.ofMillis(20))
                .build();

        try (TuiRunner runner = TuiRunner.create(config)) {
            assertThat(runner).isNotNull();
            assertThat(backend.rawOutput()).contains("\033[>31u");
        }

        assertThat(backend.rawOutput()).contains("\033[<u");
    }

    @Test
    @DisplayName("TuiRunner with LEGACY protocol sends no Kitty sequences")
    void tuiRunnerLegacyProtocolLifecycle() throws Exception {
        TestBackend backend = new TestBackend(80, 24);
        TuiConfig config = TuiConfig.builder()
                .backend(backend)
                .keyboardProtocol(KeyboardProtocol.LEGACY)
                .pollTimeout(Duration.ofMillis(20))
                .build();

        try (TuiRunner runner = TuiRunner.create(config)) {
            assertThat(runner).isNotNull();
            assertThat(backend.rawOutput()).doesNotContain("\033[>");
        }

        assertThat(backend.rawOutput()).doesNotContain("\033[<u");
    }

    @Test
    @DisplayName("InlineTuiRunner with AUTO protocol pushes on startup and pops on close")
    void inlineTuiRunnerAutoProtocolLifecycle() {
        TestBackend backend = new TestBackend(80, 24);
        InlineTuiConfig config = InlineTuiConfig.builder(4)
                .keyboardProtocol(KeyboardProtocol.AUTO)
                .pollTimeout(Duration.ofMillis(20))
                .build();

        try (InlineTuiRunner runner = InlineTuiRunner.create(backend, config)) {
            assertThat(runner).isNotNull();
            assertThat(backend.rawOutput()).contains("\033[>5u");
        }

        assertThat(backend.rawOutput()).contains("\033[<u");
    }

    @Test
    @DisplayName("TuiRunner does not pop keyboard protocol when startup fails before push")
    void tuiRunnerDoesNotPopIfPushDidNotHappen() {
        TestBackend backend = new TestBackend(80, 24) {
            @Override
            public void enableRawMode() throws IOException {
                throw new IOException("not a tty");
            }
        };
        TuiConfig config = TuiConfig.builder()
                .backend(backend)
                .keyboardProtocol(KeyboardProtocol.AUTO)
                .pollTimeout(Duration.ofMillis(20))
                .build();

        assertThatThrownBy(() -> TuiRunner.create(config)).isInstanceOf(IOException.class);

        assertThat(backend.rawOutput())
                .as("no Kitty push happened, so no pop may leak to the output")
                .doesNotContain("\033[>")
                .doesNotContain("\033[<u");
    }

    @Test
    @DisplayName("TuiRunner pops exactly once when startup fails after push")
    void tuiRunnerPopsOnceWhenFailureFollowsPush() {
        TestBackend backend = new TestBackend(80, 24) {
            @Override
            public void hideCursor() throws IOException {
                throw new IOException("terminal write failed");
            }
        };
        TuiConfig config = TuiConfig.builder()
                .backend(backend)
                .keyboardProtocol(KeyboardProtocol.AUTO)
                .hideCursor(true)
                .pollTimeout(Duration.ofMillis(20))
                .build();

        assertThatThrownBy(() -> TuiRunner.create(config)).isInstanceOf(IOException.class);

        String output = backend.rawOutput();
        assertThat(countOccurrences(output, "\033[>5u")).as("pushed once").isEqualTo(1);
        assertThat(countOccurrences(output, "\033[<u")).as("popped once").isEqualTo(1);
    }

    @Test
    @DisplayName("InlineTuiRunner does not pop keyboard protocol when startup fails before push")
    void inlineTuiRunnerDoesNotPopIfPushDidNotHappen() {
        TestBackend backend = new TestBackend(80, 24) {
            @Override
            public void enableRawMode() throws IOException {
                throw new IOException("not a tty");
            }
        };
        InlineTuiConfig config = InlineTuiConfig.builder(4)
                .keyboardProtocol(KeyboardProtocol.AUTO)
                .pollTimeout(Duration.ofMillis(20))
                .build();

        assertThatThrownBy(() -> InlineTuiRunner.create(backend, config))
                .isInstanceOf(RuntimeException.class);

        assertThat(backend.rawOutput())
                .as("no Kitty push happened, so no pop may leak to the output")
                .doesNotContain("\033[>")
                .doesNotContain("\033[<u");
    }

    @Test
    @DisplayName("InlineTuiRunner with LEGACY and a failed startup emits no Kitty sequences")
    void inlineTuiRunnerLegacyDoesNotPopOnFailure() {
        TestBackend backend = new TestBackend(80, 24) {
            @Override
            public void enableRawMode() throws IOException {
                throw new IOException("not a tty");
            }
        };
        InlineTuiConfig config = InlineTuiConfig.builder(4)
                .keyboardProtocol(KeyboardProtocol.LEGACY)
                .pollTimeout(Duration.ofMillis(20))
                .build();

        assertThatThrownBy(() -> InlineTuiRunner.create(backend, config))
                .isInstanceOf(RuntimeException.class);

        assertThat(backend.rawOutput())
                .doesNotContain("\033[>")
                .doesNotContain("\033[<u");
    }

    @Test
    @DisplayName("TuiRunner with the default protocol starts on a backend without raw output")
    void tuiRunnerDefaultProtocolWithoutRawOutput() throws Exception {
        TestBackend backend = new RawOutputUnsupportedBackend();
        TuiConfig config = TuiConfig.builder()
                .backend(backend)
                .pollTimeout(Duration.ofMillis(20))
                .build();
        assertThat(config.keyboardProtocol()).isEqualTo(KeyboardProtocol.AUTO);

        try (TuiRunner runner = TuiRunner.create(config)) {
            assertThat(runner).isNotNull();
        }
    }

    @Test
    @DisplayName("InlineTuiRunner with the default protocol starts on a backend without raw output")
    void inlineTuiRunnerDefaultProtocolWithoutRawOutput() {
        TestBackend backend = new RawOutputUnsupportedBackend();
        InlineTuiConfig config = InlineTuiConfig.builder(4)
                .pollTimeout(Duration.ofMillis(20))
                .build();

        try (InlineTuiRunner runner = InlineTuiRunner.create(backend, config)) {
            assertThat(runner).isNotNull();
        }
    }

    private static int countOccurrences(String haystack, String needle) {
        int count = 0;
        int index = haystack.indexOf(needle);
        while (index >= 0) {
            count++;
            index = haystack.indexOf(needle, index + needle.length());
        }
        return count;
    }

    @Test
    @DisplayName("InlineTuiRunner with LEGACY protocol sends no Kitty sequences")
    void inlineTuiRunnerLegacyProtocolLifecycle() {
        TestBackend backend = new TestBackend(80, 24);
        InlineTuiConfig config = InlineTuiConfig.builder(4)
                .keyboardProtocol(KeyboardProtocol.LEGACY)
                .pollTimeout(Duration.ofMillis(20))
                .build();

        try (InlineTuiRunner runner = InlineTuiRunner.create(backend, config)) {
            assertThat(runner).isNotNull();
            assertThat(backend.rawOutput()).doesNotContain("\033[>");
        }

        assertThat(backend.rawOutput()).doesNotContain("\033[<u");
    }

    private static final class RawOutputUnsupportedBackend extends TestBackend {

        RawOutputUnsupportedBackend() {
            super(80, 24);
        }

        @Override
        public void writeRaw(byte[] data) {
            throw new UnsupportedOperationException("Raw output not supported by this backend");
        }

        @Override
        public void disableKeyboardProtocol() {
            throw new AssertionError("keyboard protocol was never enabled, so it must not be disabled");
        }
    }
}
