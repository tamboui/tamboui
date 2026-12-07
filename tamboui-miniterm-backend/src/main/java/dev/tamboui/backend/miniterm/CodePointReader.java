/*
 * Copyright TamboUI Contributors
 * SPDX-License-Identifier: MIT
 */
package dev.tamboui.backend.miniterm;

import java.io.IOException;

/**
 * Turns the input units a miniterm terminal reads into Unicode code points.
 * <p>
 * On Unix miniterm reads the bytes of {@code /dev/tty}, on Windows the UTF-16 chars of the
 * console; {@link dev.tamboui.terminal.Backend#read(int)} returns code points. A multi-unit
 * sequence is always read to its end: the terminal writes it at once, so the rest of it is
 * waited for without a timeout. A unit that cannot belong to the sequence is kept for the
 * next read and the broken sequence becomes U+FFFD.
 */
final class CodePointReader {

    /** A source of input units, as {@code org.codejive.miniterm.Terminal#read(int)}. */
    @FunctionalInterface
    interface Source {
        /**
         * Reads the next input unit.
         *
         * @param timeoutMs timeout in milliseconds, -1 to wait without limit
         * @return the unit, -1 for EOF, or -2 for timeout
         * @throws IOException if reading fails
         */
        int read(int timeoutMs) throws IOException;
    }

    /** How the units of the source encode text. */
    enum Encoding {
        /** UTF-8 bytes. */
        UTF_8,
        /** UTF-16 chars. */
        UTF_16,
        /** Bytes of a single-byte charset, passed through as they are. */
        SINGLE_BYTE
    }

    static final int REPLACEMENT = 0xFFFD;
    private static final int NONE = -3;
    private static final int WAIT = -1;

    private final Source source;
    private final Encoding encoding;
    private int pending = NONE;

    CodePointReader(Source source, Encoding encoding) {
        this.source = source;
        this.encoding = encoding;
    }

    /**
     * Reads the next code point.
     *
     * @param timeoutMs timeout in milliseconds for the first unit
     * @return the code point, -1 for EOF, or -2 for timeout
     * @throws IOException if reading fails
     */
    int read(int timeoutMs) throws IOException {
        int first = next(timeoutMs);
        if (first < 0) {
            return first;
        }
        switch (encoding) {
            case UTF_8:
                return decodeUtf8(first);
            case UTF_16:
                return decodeUtf16(first);
            default:
                return first;
        }
    }

    private int next(int timeoutMs) throws IOException {
        if (pending != NONE) {
            int unit = pending;
            pending = NONE;
            return unit;
        }
        return source.read(timeoutMs);
    }

    private int decodeUtf8(int first) throws IOException {
        int length;
        int min;
        if (first < 0x80) {
            return first;
        } else if (first >= 0xC2 && first <= 0xDF) {
            length = 2;
            min = 0x80;
        } else if (first >= 0xE0 && first <= 0xEF) {
            length = 3;
            min = 0x800;
        } else if (first >= 0xF0 && first <= 0xF4) {
            length = 4;
            min = 0x10000;
        } else {
            return REPLACEMENT;
        }
        int codePoint = first & (0xFF >> (length + 1));
        for (int i = 1; i < length; i++) {
            int unit = next(WAIT);
            if (unit < 0 || (unit & 0xC0) != 0x80) {
                pending = unit;
                return REPLACEMENT;
            }
            codePoint = (codePoint << 6) | (unit & 0x3F);
        }
        if (codePoint < min || codePoint > Character.MAX_CODE_POINT
                || (codePoint >= Character.MIN_SURROGATE && codePoint <= Character.MAX_SURROGATE)) {
            return REPLACEMENT;
        }
        return codePoint;
    }

    private int decodeUtf16(int first) throws IOException {
        char high = (char) first;
        if (Character.isLowSurrogate(high)) {
            return REPLACEMENT;
        }
        if (!Character.isHighSurrogate(high)) {
            return first;
        }
        int unit = next(WAIT);
        if (unit < 0 || !Character.isLowSurrogate((char) unit)) {
            pending = unit;
            return REPLACEMENT;
        }
        return Character.toCodePoint(high, (char) unit);
    }
}
