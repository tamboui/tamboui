/*
 * Copyright TamboUI Contributors
 * SPDX-License-Identifier: MIT
 */
package dev.tamboui.demo;

import org.junit.jupiter.api.Test;

import dev.tamboui.buffer.Buffer;
import dev.tamboui.layout.Rect;

import static dev.tamboui.assertj.BufferAssertions.assertThat;

class MouseDemoTest {
    private final MouseDemo.PaintWidget canvas = new MouseDemo.PaintWidget();
    private final Rect area = new Rect(1, 1, 2, 1);
    private final Buffer buffer = Buffer.empty(area);

    @Test
    void allEightDotsUseBrailleRowOrder() {
        canvas.render(area, buffer);
        String[][] dots = {{"⠁", "⠈"}, {"⠂", "⠐"}, {"⠄", "⠠"}, {"⡀", "⢀"}};
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 2; col++) {
                canvas.clear();
                canvas.paintAbsolute(2 + col, 4 + row, 0, 255, 0, true);
                canvas.render(area, buffer);
                assertThat(buffer).hasSymbolAt(1, 1, dots[row][col]);
            }
        }
    }

    @Test
    void tapsCombineAndDragCrossesCellBoundary() {
        canvas.render(area, buffer);
        canvas.paintAbsolute(2, 4, 0, 255, 0, true);
        canvas.paintAbsolute(3, 7, 0, 255, 0, true);
        canvas.render(area, buffer);
        assertThat(buffer).hasSymbolAt(1, 1, "⢁");
        canvas.paintLineAbsolute(2, 5, 5, 5, 0, 255, 0, true);
        canvas.render(area, buffer);
        assertThat(buffer).hasSymbolAt(1, 1, "⢓").hasSymbolAt(2, 1, "⠒");
    }

    @Test
    void cellOnlyInputPaintsSolidBlocksAndOutsideDotsAreIgnored() {
        canvas.render(area, buffer);
        canvas.paintAbsolute(1, 1, 0, 255, 0, false);
        canvas.paintAbsolute(1, 4, 0, 255, 0, true);
        canvas.paintAbsolute(4, 3, 0, 255, 0, true);
        canvas.render(area, buffer);
        assertThat(buffer).hasSymbolAt(1, 1, "█").hasSymbolAt(2, 1, " ");
    }
}
