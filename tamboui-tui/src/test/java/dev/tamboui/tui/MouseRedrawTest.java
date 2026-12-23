/*
 * Copyright TamboUI Contributors
 * SPDX-License-Identifier: MIT
 */
package dev.tamboui.tui;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import dev.tamboui.terminal.TestBackend;
import dev.tamboui.tui.event.KeyEvent;
import dev.tamboui.tui.event.MouseButton;
import dev.tamboui.tui.event.MouseEvent;

import static org.assertj.core.api.Assertions.assertThat;

class MouseRedrawTest {

    @Test
    @Timeout(5)
    void paintsDuringLongDragsAndBeforeRelease() throws Exception {
        TuiConfig config = TuiConfig.builder().backend(new TestBackend(80, 24)).noTick().build();
        List<Integer> positions = new ArrayList<>();
        List<Integer> frames = new ArrayList<>();
        try (TuiRunner runner = TuiRunner.create(config)) {
            for (int i = 0; i < 200; i++) {
                runner.dispatch(MouseEvent.drag(MouseButton.LEFT, i % 80, 2));
            }
            runner.dispatch(MouseEvent.release(MouseButton.LEFT, 39, 2));
            runner.run((event, tui) -> {
                MouseEvent mouse = (MouseEvent) event;
                if (mouse.isRelease()) {
                    tui.quit();
                } else {
                    positions.add(mouse.x());
                }
                return true;
            }, frame -> frames.add(positions.size()));
        }
        assertThat(positions).hasSize(200);
        assertThat(frames).startsWith(0).endsWith(200);
        assertThat(frames.size()).isBetween(3, 10);
    }

    @Test
    @Timeout(5)
    void deliversEveryWheelStepButPaintsOnceBeforeTheNextKey() throws Exception {
        TuiConfig config = TuiConfig.builder().backend(new TestBackend(80, 24)).noTick().build();
        List<Integer> frames = new ArrayList<>();
        AtomicInteger position = new AtomicInteger();
        try (TuiRunner runner = TuiRunner.create(config)) {
            for (int i = 0; i < 12; i++) {
                runner.dispatch(MouseEvent.scrollDown(1, 2));
            }
            runner.dispatch(KeyEvent.ofChar('x'));
            runner.dispatch(MouseEvent.scrollDown(1, 2));
            runner.dispatch(KeyEvent.ofChar('q'));
            runner.run((event, tui) -> {
                if (event instanceof MouseEvent) {
                    // A final step at the scroll limit must not cancel an earlier redraw.
                    return position.incrementAndGet() != 12;
                }
                if (event instanceof KeyEvent && ((KeyEvent) event).isChar('q')) {
                    tui.quit();
                }
                return false;
            }, frame -> frames.add(position.get()));
        }
        assertThat(frames).containsExactly(0, 12, 13);
    }
}
