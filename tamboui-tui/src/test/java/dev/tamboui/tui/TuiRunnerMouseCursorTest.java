package dev.tamboui.tui;

import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import dev.tamboui.buffer.Buffer;
import dev.tamboui.buffer.DiffResult;
import dev.tamboui.layout.Position;
import dev.tamboui.layout.Rect;
import dev.tamboui.layout.Size;
import dev.tamboui.style.MouseCursor;
import dev.tamboui.terminal.Backend;
import dev.tamboui.terminal.Frame;
import dev.tamboui.terminal.TestBackend;
import dev.tamboui.tui.event.KeyEvent;
import dev.tamboui.tui.event.MouseButton;
import dev.tamboui.tui.event.MouseEvent;
import dev.tamboui.tui.event.MouseEventKind;
import dev.tamboui.tui.overlay.DebugOverlay;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests for automatic OSC 22 mouse cursor management in {@link TuiRunner}.
 */
class TuiRunnerMouseCursorTest {

    private static final String OSC22_PREFIX = "\u001b]22;";
    private static final String OSC22_RESET = "\u001b]22;\u001b\\";

    private static TuiConfig.Builder testConfig(Backend backend) {
        return TuiConfig.builder()
                .rawMode(false)
                .alternateScreen(false)
                .hideCursor(false)
                .mouseCapture(true)
                .mouseMotion(true)
                .noTick()
                .shutdownHook(false)
                .pollTimeout(Duration.ofMillis(10))
                .backend(backend);
    }

    private static String extractOsc22Sequences(String rawOutput) {
        StringBuilder sb = new StringBuilder();
        int idx = 0;
        while ((idx = rawOutput.indexOf(OSC22_PREFIX, idx)) >= 0) {
            int end = rawOutput.indexOf("\u001b\\", idx + OSC22_PREFIX.length());
            if (end < 0) {
                break;
            }
            sb.append(rawOutput, idx, end + 2);
            idx = end + 2;
        }
        return sb.toString();
    }

    private static void awaitEventLoopBarrier(TuiRunner runner) throws InterruptedException {
        CountDownLatch latch = new CountDownLatch(1);
        runner.runLater(latch::countDown);
        assertThat(latch.await(2, TimeUnit.SECONDS)).isTrue();
    }

    @Test
    @DisplayName("hover transitions emit deduplicated OSC 22 sequences and close resets cursor")
    void hoverTransitionsDeduplicateAndResetOnClose() throws Exception {
        TestBackend backend = new TestBackend(40, 20);
        try (TuiRunner runner = TuiRunner.create(testConfig(backend).build())) {
            Thread t = new Thread(() -> {
                try {
                    runner.run(
                            (event, r) -> false,
                            frame -> {
                                frame.setMouseCursor(new Rect(0, 0, 15, 20), MouseCursor.TEXT);
                                frame.setMouseCursor(new Rect(15, 0, 1, 20), MouseCursor.COL_RESIZE);
                                frame.setMouseCursor(new Rect(16, 0, 10, 20), MouseCursor.POINTER);
                            }
                    );
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }, "test-tui-runner");
            t.start();
            awaitEventLoopBarrier(runner);

            // Non-uniform frame before any mouse event: nothing emitted yet
            assertThat(extractOsc22Sequences(backend.rawOutput())).isEmpty();

            // Move into TEXT region twice -> emitted only once
            runner.dispatch(MouseEvent.move(5, 5));
            runner.dispatch(MouseEvent.move(6, 5));
            awaitEventLoopBarrier(runner);
            assertThat(extractOsc22Sequences(backend.rawOutput()))
                    .isEqualTo("\u001b]22;text\u001b\\");

            // Move onto split divider -> COL_RESIZE
            runner.dispatch(MouseEvent.move(15, 5));
            awaitEventLoopBarrier(runner);
            assertThat(extractOsc22Sequences(backend.rawOutput()))
                    .isEqualTo("\u001b]22;text\u001b\\\u001b]22;col-resize\u001b\\");

            // Move outside all regions -> reset
            runner.dispatch(MouseEvent.move(35, 5));
            runner.dispatch(MouseEvent.move(36, 5));
            awaitEventLoopBarrier(runner);
            assertThat(extractOsc22Sequences(backend.rawOutput()))
                    .isEqualTo("\u001b]22;text\u001b\\\u001b]22;col-resize\u001b\\" + OSC22_RESET);

            // Move onto POINTER and quit
            runner.dispatch(MouseEvent.move(20, 5));
            awaitEventLoopBarrier(runner);
            runner.quit();
            t.join(2000);
        }

        // close() resets cursor after POINTER
        assertThat(extractOsc22Sequences(backend.rawOutput()))
                .isEqualTo("\u001b]22;text\u001b\\\u001b]22;col-resize\u001b\\"
                        + OSC22_RESET + "\u001b]22;pointer\u001b\\" + OSC22_RESET);
    }

    @Test
    @DisplayName("layout change under stationary pointer updates cursor on redraw")
    void layoutChangeUnderStationaryPointerUpdatesCursor() throws Exception {
        TestBackend backend = new TestBackend(40, 20);
        AtomicBoolean showModal = new AtomicBoolean(false);
        try (TuiRunner runner = TuiRunner.create(testConfig(backend).build())) {
            Thread t = new Thread(() -> {
                try {
                    runner.run(
                            (event, r) -> {
                                if (event instanceof KeyEvent) {
                                    showModal.set(!showModal.get());
                                    return true;
                                }
                                return false;
                            },
                            frame -> {
                                frame.setMouseCursor(new Rect(0, 0, 40, 20), MouseCursor.TEXT);
                                if (showModal.get()) {
                                    frame.setMouseCursor(new Rect(5, 5, 20, 10), MouseCursor.DEFAULT);
                                }
                            }
                    );
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }, "test-tui-runner");
            t.start();
            awaitEventLoopBarrier(runner);

            // Uniform full-frame TEXT applied immediately even before mouse event
            assertThat(extractOsc22Sequences(backend.rawOutput()))
                    .isEqualTo("\u001b]22;text\u001b\\");

            // Position pointer inside modal coordinates
            runner.dispatch(MouseEvent.move(10, 8));
            awaitEventLoopBarrier(runner);
            // Still TEXT -> deduplicated
            assertThat(extractOsc22Sequences(backend.rawOutput()))
                    .isEqualTo("\u001b]22;text\u001b\\");

            // Key opens modal under stationary mouse -> switches to DEFAULT
            runner.dispatch(KeyEvent.ofChar('m'));
            awaitEventLoopBarrier(runner);
            assertThat(extractOsc22Sequences(backend.rawOutput()))
                    .isEqualTo("\u001b]22;text\u001b\\\u001b]22;default\u001b\\");

            // Key closes modal -> switches back to TEXT
            runner.dispatch(KeyEvent.ofChar('m'));
            awaitEventLoopBarrier(runner);
            assertThat(extractOsc22Sequences(backend.rawOutput()))
                    .isEqualTo("\u001b]22;text\u001b\\\u001b]22;default\u001b\\\u001b]22;text\u001b\\");

            runner.quit();
            t.join(2000);
        }
    }

    @Test
    @DisplayName("dragging a moving split divider does not flicker cursor to reset")
    void draggingDividerDoesNotFlicker() throws Exception {
        TestBackend backend = new TestBackend(40, 20);
        AtomicInteger dividerX = new AtomicInteger(10);
        try (TuiRunner runner = TuiRunner.create(testConfig(backend).build())) {
            Thread t = new Thread(() -> {
                try {
                    runner.run(
                            (event, r) -> {
                                if (event instanceof MouseEvent) {
                                    MouseEvent me = (MouseEvent) event;
                                    if (me.kind() == MouseEventKind.DRAG) {
                                        dividerX.set(me.x());
                                        return true;
                                    }
                                }
                                return false;
                            },
                            frame -> frame.setMouseCursor(
                                    new Rect(dividerX.get(), 0, 1, 20), MouseCursor.COL_RESIZE)
                    );
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }, "test-tui-runner");
            t.start();
            awaitEventLoopBarrier(runner);

            runner.dispatch(MouseEvent.move(10, 5));
            runner.dispatch(MouseEvent.press(MouseButton.LEFT, 10, 5));
            runner.dispatch(MouseEvent.drag(MouseButton.LEFT, 15, 5));
            runner.dispatch(MouseEvent.drag(MouseButton.LEFT, 22, 5));
            awaitEventLoopBarrier(runner);

            // Should have emitted COL_RESIZE once and NEVER reset mid-drag
            assertThat(extractOsc22Sequences(backend.rawOutput()))
                    .isEqualTo("\u001b]22;col-resize\u001b\\");

            runner.quit();
            t.join(2000);
        }
    }

    @Test
    @DisplayName("no OSC 22 sequences emitted when no cursor regions are registered")
    void noOsc22WhenUnused() throws Exception {
        TestBackend backend = new TestBackend(40, 20);
        try (TuiRunner runner = TuiRunner.create(testConfig(backend).build())) {
            Thread t = new Thread(() -> {
                try {
                    runner.run((event, r) -> false, frame -> { });
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }, "test-tui-runner");
            t.start();
            awaitEventLoopBarrier(runner);

            runner.dispatch(MouseEvent.move(5, 5));
            awaitEventLoopBarrier(runner);
            runner.quit();
            t.join(2000);
        }

        assertThat(extractOsc22Sequences(backend.rawOutput())).isEmpty();
    }

    @Test
    @DisplayName("mouseCursors(false) suppresses all OSC 22 output")
    void mouseCursorsDisabledSuppressesOsc22() throws Exception {
        TestBackend backend = new TestBackend(40, 20);
        TuiConfig config = testConfig(backend).mouseCursors(false).build();
        try (TuiRunner runner = TuiRunner.create(config)) {
            Thread t = new Thread(() -> {
                try {
                    runner.run(
                            (event, r) -> false,
                            frame -> frame.setMouseCursor(frame.area(), MouseCursor.POINTER)
                    );
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }, "test-tui-runner");
            t.start();
            awaitEventLoopBarrier(runner);

            runner.dispatch(MouseEvent.move(5, 5));
            awaitEventLoopBarrier(runner);
            runner.quit();
            t.join(2000);
        }

        assertThat(extractOsc22Sequences(backend.rawOutput())).isEmpty();
    }

    @Test
    @DisplayName("mouseCapture(false) suppresses OSC 22 output even for full-frame cursors")
    void mouseCaptureDisabledSuppressesOsc22() throws Exception {
        TestBackend backend = new TestBackend(40, 20);
        TuiConfig config = testConfig(backend).mouseCapture(false).mouseMotion(false).build();
        try (TuiRunner runner = TuiRunner.create(config)) {
            Thread t = new Thread(() -> {
                try {
                    runner.run(
                            (event, r) -> false,
                            frame -> frame.setMouseCursor(frame.area(), MouseCursor.TEXT)
                    );
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }, "test-tui-runner");
            t.start();
            awaitEventLoopBarrier(runner);
            runner.quit();
            t.join(2000);
        }

        assertThat(extractOsc22Sequences(backend.rawOutput())).isEmpty();
    }

    @Test
    @DisplayName("error screen resets active mouse cursor back to default")
    void errorScreenResetsMouseCursor() throws Exception {
        TestBackend backend = new TestBackend(60, 20);
        AtomicBoolean failRender = new AtomicBoolean(false);
        try (TuiRunner runner = TuiRunner.create(testConfig(backend).build())) {
            Thread t = new Thread(() -> {
                try {
                    runner.run(
                            (event, r) -> {
                                if (event instanceof KeyEvent) {
                                    failRender.set(true);
                                    return true;
                                }
                                return false;
                            },
                            frame -> {
                                if (failRender.get()) {
                                    throw new IllegalStateException("boom");
                                }
                                frame.setMouseCursor(frame.area(), MouseCursor.WAIT);
                            }
                    );
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }, "test-tui-runner");
            t.start();
            awaitEventLoopBarrier(runner);

            assertThat(extractOsc22Sequences(backend.rawOutput()))
                    .isEqualTo("\u001b]22;wait\u001b\\");

            // Trigger render error -> error display resets cursor
            runner.dispatch(KeyEvent.ofChar('x'));
            Thread.sleep(60);
            assertThat(extractOsc22Sequences(backend.rawOutput()))
                    .isEqualTo("\u001b]22;wait\u001b\\" + OSC22_RESET);

            runner.quit();
            t.join(2000);
        }
    }

    @Test
    @DisplayName("backend without raw output degrades gracefully")
    void backendWithoutRawOutputDegradesGracefully() throws Exception {
        Backend noRawBackend = new NoRawBackend();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        try (TuiRunner runner = TuiRunner.create(testConfig(noRawBackend).build())) {
            Thread t = new Thread(() -> {
                try {
                    runner.run(
                            (event, r) -> false,
                            frame -> frame.setMouseCursor(frame.area(), MouseCursor.POINTER)
                    );
                } catch (Throwable th) {
                    failure.set(th);
                }
            }, "test-tui-runner");
            t.start();
            awaitEventLoopBarrier(runner);

            runner.dispatch(MouseEvent.move(5, 5));
            awaitEventLoopBarrier(runner);
            runner.quit();
            t.join(2000);
        }

        assertThat(failure.get()).isNull();
    }

    @Test
    @DisplayName("DebugOverlay registers DEFAULT cursor over its overlay rect")
    void debugOverlayRegistersDefaultCursor() {
        DebugOverlay overlay = new DebugOverlay("TestBackend", Duration.ofMillis(40), Duration.ofMillis(40));
        overlay.toggle();
        Frame frame = Frame.forTesting(Buffer.empty(Rect.of(80, 24)));
        frame.setMouseCursor(frame.area(), MouseCursor.TEXT);

        overlay.render(frame, frame.area());

        // Top-right area covered by overlay resolves to DEFAULT, elsewhere stays TEXT
        assertThat(frame.mouseCursorAt(70, 2)).contains(MouseCursor.DEFAULT);
        assertThat(frame.mouseCursorAt(2, 2)).contains(MouseCursor.TEXT);
    }

    /**
     * Minimal backend whose {@link #writeRaw(byte[])} inherits the default
     * {@link UnsupportedOperationException}.
     */
    private static final class NoRawBackend implements Backend {

        @Override
        public void draw(DiffResult diff) {
        }

        @Override
        public void flush() {
        }

        @Override
        public void clear() {
        }

        @Override
        public Size size() {
            return new Size(40, 20);
        }

        @Override
        public void showCursor() {
        }

        @Override
        public void hideCursor() {
        }

        @Override
        public Position getCursorPosition() {
            return Position.ORIGIN;
        }

        @Override
        public void setCursorPosition(Position position) {
        }

        @Override
        public void enterAlternateScreen() {
        }

        @Override
        public void leaveAlternateScreen() {
        }

        @Override
        public void enableRawMode() {
        }

        @Override
        public void disableRawMode() {
        }

        @Override
        public void onResize(Runnable handler) {
        }

        @Override
        public int read(int timeoutMs) throws IOException {
            try {
                Thread.sleep(Math.min(timeoutMs, 10));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return -2;
        }

        @Override
        public int peek(int timeoutMs) {
            return -2;
        }

        @Override
        public void close() {
        }
    }
}
