/*
 * Copyright TamboUI Contributors
 * SPDX-License-Identifier: MIT
 */
package dev.tamboui.terminal;

import java.io.IOException;

/** The input side of a terminal, including any input buffered during capability detection. */
public interface TerminalInput {
    /**
     * Reads a single character from the terminal input with timeout.
     *
     * @param timeoutMs timeout in milliseconds
     * @return the character read, -1 for EOF, or -2 for timeout
     * @throws IOException if an I/O error occurs
     */
    int read(int timeoutMs) throws IOException;

    /**
     * Peeks at the next character without consuming it.
     *
     * @param timeoutMs timeout in milliseconds
     * @return the character peeked, -1 for EOF, or -2 for timeout
     * @throws IOException if an I/O error occurs
     */
    int peek(int timeoutMs) throws IOException;

}
