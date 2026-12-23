/*
 * Copyright TamboUI Contributors
 * SPDX-License-Identifier: MIT
 */
package dev.tamboui.tui;

import java.io.IOException;
import java.time.Duration;

import org.junit.jupiter.api.Test;

import dev.tamboui.layout.Size;
import dev.tamboui.terminal.TestBackend;
import dev.tamboui.tui.event.MouseEvent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PixelMouseTest {
    private static final String SUPPORTED = "\033[?1016;2$y\033[6;36;18t\033[?1c";
    private static final String CLICK = "\033[<0;372;361M";

    @Test
    void sameCellDifferentPixels() throws Exception {
        TestBackend backend = scripted(SUPPORTED + CLICK + "\033[<0;373;361m");
        TuiConfig config = TuiConfig.builder().backend(backend).mouseCapture(true)
                .mouseCoordinates(MouseCoordinates.AUTO).build();
        try (TuiRunner runner = TuiRunner.create(config.toBuilder().build())) {
            assertThat(runner.mouseCellSize()).isEqualTo(new Size(18, 36));
            MouseEvent press = (MouseEvent) runner.pollEvent(Duration.ofSeconds(1));
            MouseEvent release = (MouseEvent) runner.pollEvent(Duration.ofSeconds(1));
            assertThat(press.hasPixels()).isTrue();
            assertThat(press.x()).isEqualTo(20);
            assertThat(press.y()).isEqualTo(10);
            assertThat(press.pixelX()).isEqualTo(371);
            assertThat(press.pixelY()).isEqualTo(360);
            assertThat(release.x()).isEqualTo(20);
            assertThat(release.pixelX()).isEqualTo(372);
            assertThat(release.isRelease()).isTrue();
        }
        assertThat(backend.rawOutput()).containsSubsequence("\033[?1016h", "\033[?1016l");
    }

    @Test
    void fallsBackForUnsupportedUnknownOrConflictingGeometry() throws Exception {
        for (String reply : new String[]{"", "\033[6;36;18t", "\033[?1016;2$y",
                "\033[?1016;2$y\033[6;0;0t", "\033[?1016;2$y\033[6;16;8t\033[6;36;18t"}) {
            TestBackend backend = scripted(reply + "\033[?1c" + CLICK);
            try (TuiRunner runner = TuiRunner.create(TuiConfig.builder().backend(backend)
                    .mouseCapture(true).mouseCoordinates(MouseCoordinates.AUTO).build())) {
                MouseEvent event = (MouseEvent) runner.pollEvent(Duration.ofSeconds(1));
                assertThat(event.x()).isEqualTo(371);
                assertThat(event.hasPixels()).isFalse();
            }
            assertThat(backend.rawOutput()).doesNotContain("\033[?1016h", "\033[?1016l");
        }
    }

    @Test
    void doesNotResetParentModeOrProbeByDefault() throws Exception {
        TestBackend inherited = scripted("\033[?1016;1$y\033[6;16;8t\033[?1c");
        try (TuiRunner runner = TuiRunner.create(TuiConfig.builder().backend(inherited)
                .mouseCapture(true).mouseCoordinates(MouseCoordinates.PIXEL).build())) {
            assertThat(runner.mouseCellSize()).isEqualTo(new Size(8, 16));
        }
        assertThat(inherited.rawOutput()).doesNotContain("\033[?1016l");
        TestBackend legacy = scripted("");
        try (TuiRunner runner = TuiRunner.create(TuiConfig.builder().backend(legacy).mouseCapture(true).build())) {
            assertThat(runner.mouseCellSize()).isEqualTo(Size.ZERO);
        }
        assertThat(legacy.rawOutput()).doesNotContain("\033[?1016$p");
        assertThatThrownBy(() -> TuiRunner.create(TuiConfig.builder().backend(scripted("\033[?1c"))
                .mouseCapture(true).mouseCoordinates(MouseCoordinates.PIXEL).build()))
                .isInstanceOf(IOException.class);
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
}
