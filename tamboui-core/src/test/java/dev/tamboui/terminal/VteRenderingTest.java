/*
 * Copyright TamboUI Contributors
 * SPDX-License-Identifier: MIT
 */
package dev.tamboui.terminal;

import org.junit.jupiter.api.Test;

import dev.tamboui.buffer.Buffer;
import dev.tamboui.buffer.Cell;
import dev.tamboui.buffer.DiffResult;
import dev.tamboui.layout.Rect;
import dev.tamboui.style.Style;
import dev.tamboui.text.CharWidth;
import dev.tamboui.text.Line;
import dev.tamboui.text.Span;

import static org.assertj.core.api.Assertions.assertThat;

class VteRenderingTest {

    @Test
    void measuresCursorAdvanceWithoutChangingGraphemeBoundaries() {
        assertThat(CharWidth.of("👩‍💻")).isEqualTo(4);
        assertThat(CharWidth.of("🗣️🕯️")).isEqualTo(2);
        assertThat(CharWidth.of("🇫🇷👍🏽✅世e\u0301")).isEqualTo(11);
        assertThat(CharWidth.substringByWidth("👩‍💻A", 3)).isEmpty();
        assertThat(CharWidth.substringByWidth("👩‍💻A", 4)).isEqualTo("👩‍💻");
        assertThat(CharWidth.substringByWidthFromEnd("A👩‍💻", 3)).isEmpty();
    }

    @Test
    void styledSpansAndDiffUseTheSameColumnsAfterEmoji() {
        Rect area = Rect.of(12, 1);
        Buffer previous = Buffer.empty(area);
        Buffer next = Buffer.empty(area);
        Line line = Line.from(Span.raw("👩‍💻"), new Span("A", Style.EMPTY.bold()), Span.raw("🕯️B"));
        assertThat(next.setLine(0, 0, line, 7)).isEqualTo(7);
        assertThat(next.get(0, 0).symbol()).isEqualTo("👩‍💻");
        for (int x = 1; x <= 3; x++) {
            assertThat(next.get(x, 0).isContinuation()).isTrue();
        }
        assertThat(next.get(4, 0).symbol()).isEqualTo("A");
        assertThat(next.get(5, 0).symbol()).isEqualTo("🕯️");
        assertThat(next.get(6, 0).symbol()).isEqualTo("B");
        assertThat(next.toAnsiStringTrimmed()).contains("👩‍💻", "🕯️B");

        previous.setLine(0, 0, line, 7);
        next.setString(4, 0, "X", Style.EMPTY);
        DiffResult diff = new DiffResult();
        previous.diff(next, diff);
        assertThat(diff.runCount()).isEqualTo(1);
        assertThat(diff.xOf(diff.runStart(0))).isEqualTo(4);
    }

    @Test
    void overwritingAnyContinuationClearsTheRestOfTheOldGrapheme() {
        for (int x = 1; x < 4; x++) {
            Buffer buffer = Buffer.withLines("👩‍💻A");
            buffer.set(x, 0, new Cell("X", Style.EMPTY));
            for (int col = 0; col < 4; col++) {
                assertThat(buffer.get(col, 0).symbol()).isEqualTo(col == x ? "X" : " ");
            }
            assertThat(buffer.get(4, 0).symbol()).isEqualTo("A");
        }
    }

    @Test
    void aClusterThatDoesNotFitDoesNotLeakAcrossTheRightEdge() {
        Buffer buffer = Buffer.empty(Rect.of(3, 1));
        buffer.setString(0, 0, "👩‍💻A", Style.EMPTY);
        assertThat(buffer.toAnsiStringTrimmed()).doesNotContain("👩", "💻", "A");
    }
}
