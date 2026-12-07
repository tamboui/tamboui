/*
 * Copyright TamboUI Contributors
 * SPDX-License-Identifier: MIT
 */
package dev.tamboui.backend.miniterm;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static dev.tamboui.backend.miniterm.CodePointReader.REPLACEMENT;
import static org.assertj.core.api.Assertions.assertThat;

class CodePointReaderTest {

    private static final String CJK = "世";
    private static final String ZWJ = "👩‍💻";
    private static final String FLAG = "🇫🇷";
    private static final String TEXT = "aé" + CJK + ZWJ + FLAG;

    @Test
    @DisplayName("UTF-8 bytes decode to the code points of the text")
    void decodesUtf8() throws IOException {
        CodePointReader reader = utf8(bytes(TEXT));

        assertThat(readAll(reader)).isEqualTo(codePoints(TEXT));
    }

    @Test
    @DisplayName("UTF-16 chars decode to the code points of the text, surrogate pairs joined")
    void decodesUtf16() throws IOException {
        CodePointReader reader = new CodePointReader(source(chars(TEXT)), CodePointReader.Encoding.UTF_16);

        assertThat(readAll(reader)).isEqualTo(codePoints(TEXT));
    }

    @Test
    @DisplayName("Single-byte input is passed through")
    void passesSingleBytesThrough() throws IOException {
        CodePointReader reader = new CodePointReader(source(0xE9, 'a'), CodePointReader.Encoding.SINGLE_BYTE);

        assertThat(readAll(reader)).containsExactly(0xE9, (int) 'a');
    }

    @Test
    @DisplayName("Continuation bytes are waited for without a timeout")
    void waitsForContinuationBytes() throws IOException {
        List<Integer> timeouts = new ArrayList<>();
        Deque<Integer> units = new ArrayDeque<>(bytes(CJK));
        CodePointReader reader = new CodePointReader(timeout -> {
            timeouts.add(timeout);
            return units.poll();
        }, CodePointReader.Encoding.UTF_8);

        assertThat(reader.read(0)).isEqualTo(CJK.codePointAt(0));
        assertThat(timeouts).containsExactly(0, -1, -1);
    }

    @Test
    @DisplayName("Timeout and EOF are returned as they are")
    void returnsTimeoutAndEof() throws IOException {
        CodePointReader reader = utf8(listOf(-2, -1));

        assertThat(reader.read(10)).isEqualTo(-2);
        assertThat(reader.read(10)).isEqualTo(-1);
    }

    @Test
    @DisplayName("Bytes that cannot start a UTF-8 sequence become U+FFFD")
    void rejectsInvalidLeadBytes() throws IOException {
        // lone continuation, overlong 2-byte leaders, leader beyond U+10FFFF
        CodePointReader reader = utf8(listOf(0x80, 0xC0, 0xC1, 0xF5, 0xFF, 'a'));

        assertThat(readAll(reader)).containsExactly(REPLACEMENT, REPLACEMENT, REPLACEMENT, REPLACEMENT, REPLACEMENT, (int) 'a');
    }

    @Test
    @DisplayName("A cut sequence becomes U+FFFD and the byte that cut it is kept")
    void keepsTheByteThatCutASequence() throws IOException {
        CodePointReader reader = utf8(listOf(0xE4, 0xB8, 0x1B, '['));

        assertThat(readAll(reader)).containsExactly(REPLACEMENT, 0x1B, (int) '[');
    }

    @Test
    @DisplayName("EOF in the middle of a sequence is kept for the next read")
    void keepsEofThatCutASequence() throws IOException {
        CodePointReader reader = utf8(listOf(0xE4, -1));

        assertThat(reader.read(0)).isEqualTo(REPLACEMENT);
        assertThat(reader.read(0)).isEqualTo(-1);
    }

    @Test
    @DisplayName("Overlong encodings and encoded surrogates become U+FFFD")
    void rejectsOverlongAndSurrogates() throws IOException {
        // overlong '/' in 3 bytes, encoded U+D800, overlong U+FFFF in 4 bytes, U+110000
        CodePointReader reader = utf8(listOf(
                0xE0, 0x80, 0xAF,
                0xED, 0xA0, 0x80,
                0xF0, 0x8F, 0xBF, 0xBF,
                0xF4, 0x90, 0x80, 0x80));

        assertThat(readAll(reader)).containsExactly(REPLACEMENT, REPLACEMENT, REPLACEMENT, REPLACEMENT);
    }

    @Test
    @DisplayName("Unpaired UTF-16 surrogates become U+FFFD and the unit that cut a pair is kept")
    void rejectsUnpairedSurrogates() throws IOException {
        CodePointReader reader = new CodePointReader(
                source(0xDC00, 0xD83D, 'a'), CodePointReader.Encoding.UTF_16);

        assertThat(readAll(reader)).containsExactly(REPLACEMENT, REPLACEMENT, (int) 'a');
    }

    private static CodePointReader utf8(List<Integer> units) {
        return new CodePointReader(source(units), CodePointReader.Encoding.UTF_8);
    }

    private static CodePointReader.Source source(int... units) {
        return source(listOf(units));
    }

    private static CodePointReader.Source source(List<Integer> units) {
        Deque<Integer> queue = new ArrayDeque<>(units);
        return timeout -> queue.isEmpty() ? -1 : queue.poll();
    }

    private static List<Integer> readAll(CodePointReader reader) throws IOException {
        List<Integer> result = new ArrayList<>();
        int c;
        while ((c = reader.read(0)) != -1) {
            result.add(c);
        }
        return result;
    }

    private static List<Integer> listOf(int... values) {
        List<Integer> list = new ArrayList<>();
        for (int v : values) {
            list.add(v);
        }
        return list;
    }

    private static List<Integer> bytes(String s) {
        List<Integer> list = new ArrayList<>();
        for (byte b : s.getBytes(StandardCharsets.UTF_8)) {
            list.add(b & 0xFF);
        }
        return list;
    }

    private static List<Integer> chars(String s) {
        List<Integer> list = new ArrayList<>();
        for (char c : s.toCharArray()) {
            list.add((int) c);
        }
        return list;
    }

    private static List<Integer> codePoints(String s) {
        List<Integer> list = new ArrayList<>();
        s.codePoints().forEach(list::add);
        return list;
    }
}
