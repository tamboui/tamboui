package dev.tamboui.terminal;

import java.io.IOException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import dev.tamboui.buffer.Buffer;
import dev.tamboui.layout.Rect;
import dev.tamboui.style.MouseCursor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for mouse cursor region registration on {@link Frame},
 * propagation to {@link CompletedFrame}, and default {@link Backend} methods.
 */
class FrameMouseCursorTest {

    @Test
    @DisplayName("frame with no cursor regions returns empty everywhere")
    void emptyFrameReturnsEmpty() {
        Frame frame = Frame.forTesting(Buffer.empty(Rect.of(20, 10)));
        assertThat(frame.mouseCursorAt(0, 0)).isEmpty();
        assertThat(frame.mouseCursorAt(10, 5)).isEmpty();
    }

    @Test
    @DisplayName("overlapping regions resolve in reverse painter's order")
    void overlappingRegionsResolveLastRegisteredFirst() {
        Frame frame = Frame.forTesting(Buffer.empty(Rect.of(40, 20)));
        Rect outer = new Rect(0, 0, 40, 20);
        Rect inner = new Rect(10, 5, 10, 5);
        Rect innerMost = new Rect(12, 6, 3, 2);

        frame.setMouseCursor(outer, MouseCursor.POINTER);
        frame.setMouseCursor(inner, MouseCursor.TEXT);
        frame.setMouseCursor(innerMost, MouseCursor.COL_RESIZE);

        assertThat(frame.mouseCursorAt(1, 1)).contains(MouseCursor.POINTER);
        assertThat(frame.mouseCursorAt(10, 5)).contains(MouseCursor.TEXT);
        assertThat(frame.mouseCursorAt(13, 7)).contains(MouseCursor.COL_RESIZE);
        assertThat(frame.mouseCursorAt(50, 50)).isEmpty();
    }

    @Test
    @DisplayName("empty area is ignored and null arguments are rejected")
    void emptyAreaIgnoredAndNullRejected() {
        Frame frame = Frame.forTesting(Buffer.empty(Rect.of(20, 10)));
        frame.setMouseCursor(Rect.ZERO, MouseCursor.POINTER);
        frame.setMouseCursor(new Rect(5, 5, 0, 3), MouseCursor.TEXT);
        assertThat(frame.mouseCursorAt(0, 0)).isEmpty();
        assertThat(frame.mouseCursorAt(5, 5)).isEmpty();

        assertThatThrownBy(() -> frame.setMouseCursor(null, MouseCursor.POINTER))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> frame.setMouseCursor(Rect.of(5, 5), null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("Terminal.draw propagates mouse cursor regions to CompletedFrame")
    void terminalDrawPropagatesToCompletedFrame() {
        TestBackend backend = new TestBackend(40, 20);
        try (Terminal<TestBackend> terminal = new Terminal<>(backend)) {
            CompletedFrame completed = terminal.draw(frame -> {
                frame.setMouseCursor(new Rect(0, 0, 20, 20), MouseCursor.TEXT);
                frame.setMouseCursor(new Rect(20, 0, 1, 20), MouseCursor.COL_RESIZE);
            });

            assertThat(completed.mouseCursorAt(5, 5)).contains(MouseCursor.TEXT);
            assertThat(completed.mouseCursorAt(20, 10)).contains(MouseCursor.COL_RESIZE);
            assertThat(completed.mouseCursorAt(25, 10)).isEmpty();
            assertThat(completed.uniformMouseCursor()).isEmpty();
        }
    }

    @Test
    @DisplayName("uniformMouseCursor returns shape only when every cell in frame resolves to it")
    void uniformMouseCursorCases() {
        TestBackend backend = new TestBackend(20, 10);
        try (Terminal<TestBackend> terminal = new Terminal<>(backend)) {
            // Single full-frame cursor
            CompletedFrame full = terminal.draw(frame ->
                    frame.setMouseCursor(frame.area(), MouseCursor.WAIT));
            assertThat(full.uniformMouseCursor()).contains(MouseCursor.WAIT);

            // Full-frame cursor with a child using the same cursor
            CompletedFrame sameChild = terminal.draw(frame -> {
                frame.setMouseCursor(frame.area(), MouseCursor.TEXT);
                frame.setMouseCursor(new Rect(2, 2, 5, 3), MouseCursor.TEXT);
            });
            assertThat(sameChild.uniformMouseCursor()).contains(MouseCursor.TEXT);

            // Full-frame cursor occluded by a different full-frame cursor
            CompletedFrame overriddenFull = terminal.draw(frame -> {
                frame.setMouseCursor(frame.area(), MouseCursor.TEXT);
                frame.setMouseCursor(frame.area(), MouseCursor.WAIT);
            });
            assertThat(overriddenFull.uniformMouseCursor()).contains(MouseCursor.WAIT);

            // Full-frame cursor with a sub-region of a different cursor is NOT uniform
            CompletedFrame mixed = terminal.draw(frame -> {
                frame.setMouseCursor(frame.area(), MouseCursor.POINTER);
                frame.setMouseCursor(new Rect(2, 2, 5, 3), MouseCursor.TEXT);
            });
            assertThat(mixed.uniformMouseCursor()).isEmpty();

            // Partial region only is NOT uniform
            CompletedFrame partial = terminal.draw(frame ->
                    frame.setMouseCursor(new Rect(0, 0, 10, 10), MouseCursor.POINTER));
            assertThat(partial.uniformMouseCursor()).isEmpty();

            // No regions at all
            CompletedFrame empty = terminal.draw(frame -> { });
            assertThat(empty.uniformMouseCursor()).isEmpty();
        }
    }

    @Test
    @DisplayName("Backend default setMouseCursor and resetMouseCursor emit OSC 22 sequences")
    void backendDefaultEmitsOsc22() throws IOException {
        TestBackend backend = new TestBackend(20, 10);
        backend.setMouseCursor(MouseCursor.COL_RESIZE);
        backend.setMouseCursor(null);
        backend.resetMouseCursor();

        assertThat(backend.rawOutput())
                .isEqualTo("\u001b]22;col-resize\u001b\\\u001b]22;\u001b\\\u001b]22;\u001b\\");
    }
}
