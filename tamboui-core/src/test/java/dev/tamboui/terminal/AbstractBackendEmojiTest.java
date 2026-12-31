/*
 * Copyright TamboUI Contributors
 * SPDX-License-Identifier: MIT
 */
package dev.tamboui.terminal;

import java.io.IOException;
import java.util.Arrays;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import dev.tamboui.buffer.Buffer;
import dev.tamboui.buffer.DiffResult;
import dev.tamboui.layout.Rect;
import dev.tamboui.style.Style;
import dev.tamboui.text.CharWidth;
import dev.tamboui.text.GraphemeClusters;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Draws emoji sequences on terminals that advance the cursor differently after them, and
 * checks that the text around the sequences is where the buffer has it.
 */
class AbstractBackendEmojiTest {

    private static final String FAMILY = "👨\u200D👩\u200D👦";
    private static final String KEYBOARD = "⌨\uFE0F";
    private static final String THUMBS_UP = "👍🏽";

    private enum Advance {
        /** One advance per grapheme cluster, as in kitty or Ghostty. */
        CLUSTER,
        /** The sum of the code points, as in VTE: 6 for the family, 1 for the keyboard. */
        CODE_POINTS
    }

    @ParameterizedTest
    @EnumSource(Advance.class)
    @DisplayName("text after a sequence stays in its column")
    void textAfterSequence(Advance advance) throws IOException {
        Screen screen = new Screen(advance, 20, 1);
        screen.show(FAMILY + "ab" + KEYBOARD + "cd" + THUMBS_UP + "ef");
        assertThat(screen.row(0)).isEqualTo("##ab##cd##ef        ");
    }

    @ParameterizedTest
    @EnumSource(Advance.class)
    @DisplayName("nothing is left of a sequence once it scrolled away")
    void nothingLeftAfterScroll(Advance advance) throws IOException {
        Screen screen = new Screen(advance, 12, 2);
        screen.show("+x " + FAMILY, "+longer " + FAMILY);
        screen.show("+longer " + FAMILY, "+y");
        screen.show("+y", "");
        assertThat(screen.row(0)).isEqualTo("+y          ");
        assertThat(screen.row(1)).isEqualTo("            ");
    }

    @ParameterizedTest
    @EnumSource(Advance.class)
    @DisplayName("unchanged text a sequence is drawn over is written again")
    void unchangedTextAfterSequence(Advance advance) throws IOException {
        Screen screen = new Screen(advance, 12, 1);
        screen.show("ab世cdef");
        screen.show(FAMILY + "世cdef");
        assertThat(screen.row(0)).isEqualTo("##世_cdef    ");
    }

    @ParameterizedTest
    @EnumSource(Advance.class)
    @DisplayName("the second cell of a sequence does not keep its old character")
    void secondCellIsCleared(Advance advance) throws IOException {
        Screen screen = new Screen(advance, 6, 1);
        screen.show("abcd");
        screen.show(KEYBOARD + "cd");
        assertThat(screen.row(0)).isEqualTo("##cd  ");
        assertThat(screen.cells[0][1]).isNotEqualTo("b");
    }

    @ParameterizedTest
    @EnumSource(Advance.class)
    @DisplayName("a sequence at the right edge does not wrap onto the next row")
    void sequenceAtRightEdge(Advance advance) throws IOException {
        Screen screen = new Screen(advance, 7, 2);
        screen.show("", "second");
        screen.show("abcd" + FAMILY + "e", "second");
        assertThat(screen.row(0)).isEqualTo("abcd##e");
        assertThat(screen.row(1)).isEqualTo("second ");
    }

    /** A terminal that knows cursor moves, autowrap and text, fed with frames of a buffer. */
    private static final class Screen {

        private static final Pattern CSI = Pattern.compile("\u001b\\[([?0-9;]*)([A-Za-z])");

        private final Advance advance;
        private final String[][] cells;
        private Buffer buffer;
        private boolean autowrap = true;
        private int x;
        private int y;

        Screen(Advance advance, int width, int height) {
            this.advance = advance;
            this.cells = new String[height][width];
            for (String[] row : cells) {
                Arrays.fill(row, " ");
            }
            this.buffer = Buffer.empty(Rect.of(width, height));
        }

        void show(String... lines) throws IOException {
            Buffer next = Buffer.empty(buffer.area());
            for (int i = 0; i < lines.length; i++) {
                next.setString(0, i, lines[i], Style.EMPTY);
            }
            DiffResult diff = new DiffResult();
            buffer.diff(next, diff);
            AbstractBackendDrawTest.CapturingBackend backend = new AbstractBackendDrawTest.CapturingBackend();
            backend.draw(diff);
            buffer = next;
            feed(backend.output.toString());
        }

        /** The row on screen, with the cells the buffer gives to an emoji sequence as '#'. */
        String row(int row) {
            StringBuilder out = new StringBuilder();
            for (int col = 0; col < cells[row].length; col++) {
                int lead = col;
                while (buffer.get(lead, row).isContinuation()) {
                    lead--;
                }
                String symbol = buffer.get(lead, row).symbol();
                boolean sequence = symbol.codePointCount(0, symbol.length()) > 1;
                out.append(sequence ? "#" : cells[row][col]);
            }
            return out.toString();
        }

        private void feed(String output) {
            Matcher csi = CSI.matcher(output);
            int i = 0;
            while (i < output.length()) {
                if (csi.region(i, output.length()).lookingAt()) {
                    control(csi.group(1), csi.group(2));
                    i = csi.end();
                    continue;
                }
                int end = advance == Advance.CLUSTER
                        ? GraphemeClusters.clusterEnd(output, i)
                        : i + Character.charCount(output.codePointAt(i));
                print(output.substring(i, end));
                i = end;
            }
        }

        private void control(String params, String command) {
            if (command.equals("H")) {
                String[] position = params.split(";");
                y = Integer.parseInt(position[0]) - 1;
                x = Integer.parseInt(position[1]) - 1;
            } else if (params.equals("?7")) {
                autowrap = command.equals("h");
            }
        }

        private void print(String glyph) {
            boolean skinTone = glyph.codePointAt(0) >= 0x1F3FB && glyph.codePointAt(0) <= 0x1F3FF;
            int width = skinTone ? 2 : CharWidth.of(glyph);
            if (width == 0) {
                return;
            }
            int columns = cells[y].length;
            if (x + width > columns) {
                if (autowrap) {
                    x = 0;
                    y = Math.min(y + 1, cells.length - 1);
                } else {
                    x = columns - width;
                }
            }
            // Overwriting half of a wide character erases the other half.
            if (cells[y][x].equals("_")) {
                cells[y][x - 1] = " ";
            }
            if (x + width < columns && cells[y][x + width].equals("_")) {
                cells[y][x + width] = " ";
            }
            cells[y][x] = glyph;
            if (width == 2) {
                cells[y][x + 1] = "_";
            }
            x += width;
        }
    }
}
