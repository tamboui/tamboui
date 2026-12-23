/*
 * Copyright TamboUI Contributors
 * SPDX-License-Identifier: MIT
 */
package dev.tamboui.tui;

import java.util.EnumSet;
import java.util.Queue;

import dev.tamboui.tui.event.Event;
import dev.tamboui.tui.event.KeyCode;
import dev.tamboui.tui.event.KeyEvent;
import dev.tamboui.tui.event.MouseEvent;
import dev.tamboui.tui.event.MouseEventKind;

/**
 * Coalesces redraws, not events. The runner delivers every event in order, so each
 * handler runs and its side effects are preserved. Only intermediate frames are skipped.
 *
 * <p>For example, given three queued Down presses that each request a redraw:
 * <pre>
 * No coalescing:      handle(Down) → draw → handle(Down) → draw → handle(Down) → draw
 * Event coalescing:   handle(Down × 3) → draw
 * Redraw coalescing:  handle(Down) → handle(Down) → handle(Down) → draw
 * </pre>
 *
 * <p>Consecutive wheel, drag or move events of the same kind, or presses and repeats
 * of the same unmodified arrow or Page Up/Down key, can share a redraw. The runner
 * never waits for more input: it draws as soon as the queue is empty or the next
 * event differs. A pending redraw is honored after at most {@value #MAX_BATCH}
 * events so continuous input cannot starve the display.
 */
final class RedrawCoalescer {
    private static final int MAX_BATCH = 64;
    private static final EnumSet<KeyCode> NAVIGATION = EnumSet.of(
            KeyCode.UP, KeyCode.DOWN, KeyCode.LEFT, KeyCode.RIGHT, KeyCode.PAGE_UP, KeyCode.PAGE_DOWN);

    private int deferred;

    boolean shouldDraw(Event event, boolean requested, Queue<Event> queue) {
        if (!requested && deferred == 0) {
            return false;
        }
        if (deferred < MAX_BATCH - 1 && sameBurst(event, queue.peek())) {
            deferred++;
            return false;
        }
        deferred = 0;
        return true;
    }

    private static boolean sameBurst(Event event, Event next) {
        if (event instanceof MouseEvent && next instanceof MouseEvent) {
            MouseEvent mouse = (MouseEvent) event;
            MouseEventKind kind = mouse.kind();
            return kind == ((MouseEvent) next).kind()
                    && (mouse.isScroll() || kind == MouseEventKind.DRAG || kind == MouseEventKind.MOVE);
        }
        if (event instanceof KeyEvent && next instanceof KeyEvent) {
            KeyEvent key = (KeyEvent) event;
            KeyEvent following = (KeyEvent) next;
            // Legacy terminals send repeated presses; enhanced protocols can report explicit repeats.
            return key.code() == following.code() && NAVIGATION.contains(key.code())
                    && key.modifiers().isEmpty() && following.modifiers().isEmpty()
                    && key.isPressOrRepeat() && following.isPressOrRepeat();
        }
        return false;
    }
}
