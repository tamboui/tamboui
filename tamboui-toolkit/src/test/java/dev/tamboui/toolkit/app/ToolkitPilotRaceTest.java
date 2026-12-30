/*
 * Copyright TamboUI Contributors
 * SPDX-License-Identifier: MIT
 */
package dev.tamboui.toolkit.app;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import dev.tamboui.layout.Rect;
import dev.tamboui.layout.Size;
import dev.tamboui.terminal.TestBackend;
import dev.tamboui.toolkit.element.Element;
import dev.tamboui.tui.TuiConfig;
import dev.tamboui.tui.event.TickEvent;
import dev.tamboui.tui.pilot.ElementNotFoundException;

import static dev.tamboui.toolkit.Toolkit.column;
import static dev.tamboui.toolkit.Toolkit.text;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Regression test for #594: ToolkitPilot must not see an empty registry mid-render.
 */
class ToolkitPilotRaceTest {

    @Test
    @DisplayName("findElement waits for in-flight render instead of seeing empty registry")
    void findElementWaitsForRender() throws Exception {
        CountDownLatch enteredRender = new CountDownLatch(1);
        CountDownLatch continueRender = new CountDownLatch(1);
        AtomicBoolean shouldBlock = new AtomicBoolean(false);

        Supplier<Element> supplier = () -> {
            if (shouldBlock.get()) {
                enteredRender.countDown();
                try {
                    boolean proceeded = continueRender.await(2, TimeUnit.SECONDS);
                    if (!proceeded) {
                        throw new RuntimeException("test timed out waiting for continueRender");
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException(e);
                }
            }
            return column(text("hello").id("target"));
        };

        Size size = new Size(20, 10);
        TestBackend backend = new TestBackend(size.width(), size.height());
        TuiConfig config = TuiConfig.builder()
                .rawMode(false)
                .alternateScreen(false)
                .hideCursor(false)
                .mouseCapture(false)
                .shutdownHook(false)
                .pollTimeout(Duration.ofMillis(10))
                .noTick()
                .backend(backend)
                .build();

        try (ToolkitTestRunner test = ToolkitTestRunner.runTest(supplier, size, config)) {
            // Initial frame has target
            Rect initial = test.pilot().findElement("target");
            assertThat(initial).isNotNull();
            assertThat(test.pilot().hasElement("target")).isTrue();
            assertThat(test.pilot().hasElement("missing")).isFalse();
            assertThatThrownBy(() -> test.pilot().findElement("missing"))
                    .isInstanceOf(ElementNotFoundException.class);

            // Next render will block after registry.clear() but before repopulating
            shouldBlock.set(true);
            test.runner().tuiRunner().dispatch(TickEvent.of(1));

            // Wait until render thread is inside supplier.get() (registry is empty)
            boolean entered = enteredRender.await(2, TimeUnit.SECONDS);
            assertThat(entered).as("render should have entered blocking supplier").isTrue();

            // While registry is empty, findElement must NOT throw ElementNotFoundException immediately;
            // it must wait for the render to complete.
            ExecutorService exec = Executors.newSingleThreadExecutor();
            try {
                Future<Rect> futureArea = exec.submit(() -> test.pilot().findElement("target"));

                // Give a short window: if buggy (direct read), the future would complete immediately with error/false.
                // With fix, it should still be waiting because render is blocked.
                Thread.sleep(150);
                assertThat(futureArea.isDone()).as("findElement should wait while render is blocked").isFalse();

                // Unblock render -> registry repopulated -> waiting lookup should succeed
                continueRender.countDown();

                Rect area = futureArea.get(2, TimeUnit.SECONDS);
                assertThat(area).isNotNull();
                boolean has = test.pilot().hasElement("target");
                assertThat(has).isTrue();

                // Still correct for missing id after render completed
                assertThat(test.pilot().hasElement("missing")).isFalse();
                assertThatThrownBy(() -> test.pilot().findElement("missing"))
                        .isInstanceOf(ElementNotFoundException.class);

            } finally {
                exec.shutdownNow();
                // Ensure render not stuck if test failed early
                continueRender.countDown();
            }
        }
    }

    @Test
    @DisplayName("hasElement returns false for genuinely missing element, not timeout")
    void hasElementForMissing() throws Exception {
        Supplier<Element> supplier = () -> column(text("hello").id("target"));
        try (ToolkitTestRunner test = ToolkitTestRunner.runTest(supplier)) {
            assertThat(test.pilot().hasElement("missing")).isFalse();
            assertThat(test.pilot().hasElement("target")).isTrue();
        }
    }

    @Test
    @DisplayName("findElement from render thread reads directly without deadlock")
    void findElementFromRenderThread() throws Exception {
        Supplier<Element> supplier = () -> column(text("hello").id("target"));
        try (ToolkitTestRunner test = ToolkitTestRunner.runTest(supplier)) {
            AtomicReference<Rect> fromRenderThread = new AtomicReference<>();
            AtomicReference<Throwable> error = new AtomicReference<>();
            CountDownLatch done = new CountDownLatch(1);
            test.runner().runOnRenderThread(() -> {
                try {
                    fromRenderThread.set(test.pilot().findElement("target"));
                } catch (Throwable t) {
                    error.set(t);
                } finally {
                    done.countDown();
                }
            });
            boolean completed = done.await(2, TimeUnit.SECONDS);
            assertThat(completed).isTrue();
            assertThat(error.get()).isNull();
            assertThat(fromRenderThread.get()).isNotNull();
        }
    }
}
