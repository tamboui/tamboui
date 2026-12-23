/*
 * Copyright TamboUI Contributors
 * SPDX-License-Identifier: MIT
 */
package dev.tamboui.tui;

import java.util.Queue;

import dev.tamboui.tui.event.Event;
import dev.tamboui.tui.event.MouseEvent;
import dev.tamboui.tui.event.MouseEventKind;

/** Deliver all mouse events, but share a draw across a bounded burst already waiting in the queue. */
final class MouseRedraw {
    private static final int MAX_BATCH = 64;
    private int deferred;

    boolean shouldDraw(Event event, boolean requested, Queue<Event> queue) {
        if (!requested && deferred == 0) {
            return false;
        }
        if (deferred < MAX_BATCH - 1 && event instanceof MouseEvent && sameBurst((MouseEvent) event, queue.peek())) {
            deferred++;
            return false;
        }
        deferred = 0;
        return true;
    }

    private static boolean sameBurst(MouseEvent mouse, Event next) {
        if (!(next instanceof MouseEvent) || ((MouseEvent) next).kind() != mouse.kind()) {
            return false;
        }
        return mouse.isScroll() || mouse.kind() == MouseEventKind.DRAG || mouse.kind() == MouseEventKind.MOVE;
    }
}
