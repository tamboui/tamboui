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
import dev.tamboui.tui.event.ResizeEvent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PixelMouseTest {
    private static final String SUPPORTED = "\033[?1016;2$y\033[6;36;18t\033[?1c";
    private static final String CLICK = "\033[<0;372;361M";

    @Test
    void inBandZoomUsesTheGridAtTheTimeOfEachReport() throws Exception {
        TestBackend backend = scripted("\033[?2048;2$y" + SUPPORTED
                + "\033[48;24;80;864;1440t" + CLICK
                + "\033[48;24;80;384;640t" + CLICK);
        try (TuiRunner runner = pixels(backend)) {
            MouseEvent before = (MouseEvent) runner.pollEvent(Duration.ofSeconds(1));
            assertThat(runner.pollEvent(Duration.ofSeconds(1))).isEqualTo(ResizeEvent.of(80, 24));
            MouseEvent after = (MouseEvent) runner.pollEvent(Duration.ofSeconds(1));
            assertThat(before.pointerX()).isEqualTo(371.0 / 18);
            assertThat(before.y()).isEqualTo(10);
            assertThat(after.pointerX()).isEqualTo(371.0 / 8);
            assertThat(after.y()).isEqualTo(22);
            assertThat(runner.mouseCellSize()).isEqualTo(new Size(8, 16));
            assertThat(runner.mouseReportingDescription()).contains("8x16 px/cell", "2048");
        }
        assertThat(backend.rawOutput()).containsSubsequence("\033[?2048h", "\033[?2048l");
    }

    @Test
    void inheritedResizeModeIgnoresInvalidGeometryAndAcceptsSubparameters() throws Exception {
        TestBackend backend = scripted("\033[?2048;1$y" + SUPPORTED
                + "\033[48;0;80;384;640t\033[48;24;80;0;0t\033[48;24;80;384;641t"
                + "\033[48;24;80;384t\033[48;24;80;99999999999;640t" + CLICK
                + "\033[48;30:1;100;480:2;800t" + CLICK);
        try (TuiRunner runner = pixels(backend)) {
            MouseEvent before = (MouseEvent) runner.pollEvent(Duration.ofSeconds(1));
            assertThat(before.x()).isEqualTo(20);
            assertThat(runner.pollEvent(Duration.ofSeconds(1))).isEqualTo(ResizeEvent.of(100, 30));
            MouseEvent after = (MouseEvent) runner.pollEvent(Duration.ofSeconds(1));
            assertThat(after.x()).isEqualTo(46);
        }
        assertThat(backend.rawOutput()).doesNotContain("\033[?2048h", "\033[?2048l");
    }

    @Test
    void resizeWithout2048RequeriesEvenWhenCellCountsAreUnchanged() throws Exception {
        StringBuffer input = new StringBuffer(SUPPORTED);
        TestBackend backend = scripted(input);
        try (TuiRunner runner = pixels(backend)) {
            backend.reset();
            backend.resize(80, 24);
            assertThat(runner.pollEvent(Duration.ofSeconds(1))).isEqualTo(ResizeEvent.of(80, 24));
            assertThat(backend.rawOutput()).isEqualTo("\033[16t");
            input.append("\033[6;16;8t" + CLICK);
            MouseEvent after = (MouseEvent) runner.pollEvent(Duration.ofSeconds(1));
            assertThat(after.x()).isEqualTo(46);
            assertThat(runner.mouseCellSize()).isEqualTo(new Size(8, 16));
        }
    }

    private static TuiRunner pixels(TestBackend backend) throws Exception {
        return TuiRunner.create(TuiConfig.builder().backend(backend).noTick()
                .mouseCapture(true).mouseCoordinates(MouseCoordinates.AUTO).build());
    }

    @Test
    void zeroBasedPixelDragCanCrossEveryEdge() throws Exception {
        for (String terminal : new String[]{"kitty(0.51.1)", "ghostty 1.4.0"}) {
            TestBackend backend = scripted("\033P>|" + terminal + "\033\\" + SUPPORTED
                    + "\033[<0;0;0M\033[<32;18;36M\033[<32;1440;864M\033[<32;-1;0M\033[<0;-1;-37m");
            try (TuiRunner runner = TuiRunner.create(TuiConfig.builder().backend(backend)
                    .mouseCapture(true).mouseCoordinates(MouseCoordinates.AUTO).build())) {
                MouseEvent press = (MouseEvent) runner.pollEvent(Duration.ofSeconds(1));
                assertThat(runner.mouseReportingDescription()).contains(terminal, "18x36 px/cell", "1016 origin 0");
                assertThat(press.pixelX()).hasValue(0);
                assertThat(press.x()).isZero();
                assertThat(press.y()).isZero();
                MouseEvent boundary = (MouseEvent) runner.pollEvent(Duration.ofSeconds(1));
                assertThat(boundary.x()).isOne();
                assertThat(boundary.y()).isOne();
                MouseEvent outside = (MouseEvent) runner.pollEvent(Duration.ofSeconds(1));
                assertThat(outside.x()).isEqualTo(80);
                assertThat(outside.y()).isEqualTo(24);
                MouseEvent left = (MouseEvent) runner.pollEvent(Duration.ofSeconds(1));
                assertThat(left.x()).isEqualTo(-1);
                assertThat(left.y()).isZero();
                MouseEvent release = (MouseEvent) runner.pollEvent(Duration.ofSeconds(1));
                assertThat(release.isRelease()).isTrue();
                assertThat(release.pointerX()).isEqualTo(-1.0 / 18);
                assertThat(release.pointerY()).isEqualTo(-37.0 / 36);
                assertThat(release.pixelX()).hasValue(-1);
                assertThat(release.pixelY()).hasValue(-37);
                assertThat(release.x()).isEqualTo(-1);
                assertThat(release.y()).isEqualTo(-2);
            }
        }
    }

    @Test
    void oneBasedPixelDragCanCrossOneAxisAtATime() throws Exception {
        TestBackend backend = scripted("\033P>|XTerm(398)\033\\" + SUPPORTED
                + "\033[<32;19;36M\033[<32;18;37M\033[<0;0;-1m");
        try (TuiRunner runner = TuiRunner.create(TuiConfig.builder().backend(backend)
                .mouseCapture(true).mouseCoordinates(MouseCoordinates.AUTO).build())) {
            MouseEvent right = (MouseEvent) runner.pollEvent(Duration.ofSeconds(1));
            assertThat(runner.mouseReportingDescription()).contains("XTerm(398)", "1016 origin 1");
            assertThat(right.x()).isOne();
            assertThat(right.y()).isZero();
            MouseEvent down = (MouseEvent) runner.pollEvent(Duration.ofSeconds(1));
            assertThat(down.x()).isZero();
            assertThat(down.y()).isOne();
            MouseEvent release = (MouseEvent) runner.pollEvent(Duration.ofSeconds(1));
            assertThat(release.pixelX()).hasValue(-1);
            assertThat(release.pixelY()).hasValue(-2);
        }
    }

    @Test
    void sameCellDifferentPixels() throws Exception {
        TestBackend backend = scripted(SUPPORTED + CLICK + "\033[<0;373;361m");
        TuiConfig config = TuiConfig.builder().backend(backend).mouseCapture(true)
                .mouseCoordinates(MouseCoordinates.AUTO).build();
        try (TuiRunner runner = TuiRunner.create(config.toBuilder().build())) {
            assertThat(runner.mouseCellSize()).isEqualTo(new Size(18, 36));
            MouseEvent press = (MouseEvent) runner.pollEvent(Duration.ofSeconds(1));
            MouseEvent release = (MouseEvent) runner.pollEvent(Duration.ofSeconds(1));
            assertThat(press.pointerX()).isEqualTo(371.0 / 18);
            assertThat(press.pointerY()).isEqualTo(10);
            assertThat(press.x()).isEqualTo(20);
            assertThat(press.y()).isEqualTo(10);
            assertThat(press.pixelX()).hasValue(371);
            assertThat(press.pixelY()).hasValue(360);
            assertThat(release.x()).isEqualTo(20);
            assertThat(release.pixelX()).hasValue(372);
            assertThat(release.isRelease()).isTrue();
        }
        assertThat(backend.rawOutput()).containsSubsequence("\033[?1016h", "\033[?1016l");
    }

    @Test
    void fallsBackForUnsupportedUnknownOrConflictingGeometry() throws Exception {
        for (String reply : new String[]{"", "\033P>|kitty(0.51.1)\033\\\033[6;36;18t", "\033[?1016;2$y",
                "\033[?1016;2$y\033[6;0;0t", "\033[?1016;2$y\033[6;16;8t\033[6;36;18t"}) {
            TestBackend backend = scripted(reply + "\033[?1c" + CLICK);
            try (TuiRunner runner = TuiRunner.create(TuiConfig.builder().backend(backend)
                    .mouseCapture(true).mouseCoordinates(MouseCoordinates.AUTO).build())) {
                MouseEvent event = (MouseEvent) runner.pollEvent(Duration.ofSeconds(1));
                assertThat(event.x()).isEqualTo(371);
                assertThat(event.pixelX()).isEmpty();
                assertThat(event.pixelY()).isEmpty();
                assertThat(event.pointerX()).isEqualTo(371);
                assertThat(event.pointerY()).isEqualTo(360);
            }
            assertThat(backend.rawOutput()).doesNotContain("\033[?1016h", "\033[?1016l");
        }
    }

    @Test
    void doesNotEnableResizeReportsForCellFallback() throws Exception {
        TestBackend backend = scripted("\033[?2048;2$y\033[?1016;0$y\033[?1c" + CLICK);
        try (TuiRunner runner = pixels(backend)) {
            MouseEvent event = (MouseEvent) runner.pollEvent(Duration.ofSeconds(1));
            assertThat(event.x()).isEqualTo(371);
            assertThat(event.pixelX()).isEmpty();
        }
        assertThat(backend.rawOutput()).doesNotContain("\033[?2048h", "\033[?2048l");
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

    private static TestBackend scripted(CharSequence input) {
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
