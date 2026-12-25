/*
 * Copyright TamboUI Contributors
 * SPDX-License-Identifier: MIT
 */
package dev.tamboui.terminal;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * One startup query batch. Run before starting any input reader, then read events through
 * this object instead of the backend so that typing during startup isn't lost.
 */
public final class TerminalProbe implements TerminalInput {
    private static final String CSI = "\033[";
    private static final String QUERY = KittyKeyboardSupport.querySequence()
            + CSI + "?2026$p" + CSI + "?2027$p" + CSI + "?2048$p"
            + CSI + "?1016$p" + CSI + "16t" + CSI + ">q" + CSI + "c";
    private static final Pattern REPLY = Pattern.compile(
            "\033\\[(?:\\?([0-9;]*)c|\\?(2026|2027|2048|1016);([0-4])\\$y"
                    + "|6;([0-9]{1,5});([0-9]{1,5})t|\\?([0-9]{1,4})u)");

    private static final Pattern VERSION = Pattern.compile("\033P>\\|([ -~]+)\033\\\\\\z");

    private final Backend backend;
    private final ArrayDeque<Integer> pending = new ArrayDeque<>();
    private final Map<Integer, Integer> modes = new HashMap<>();
    private boolean queried;
    private boolean fenced;
    private int cellWidth;
    private int cellHeight;
    private int keyboardFlags = -1;
    private String terminalVersion;

    /** Result of a mode query. */
    public enum Status {
        /** The mode is switchable or permanently set. */
        SUPPORTED,
        /** The terminal rejected the mode or answered DA1 without reporting it. */
        NOT_SUPPORTED,
        /** Neither a mode report nor a fence was received. */
        NO_RESPONSE
    }

    /**
     * Wraps the backend without sending any queries.
     * @param backend source of terminal input
     */
    public TerminalProbe(Backend backend) {
        this.backend = backend;
    }

    /**
     * Sends one batch in raw mode on first use. Later calls reuse the result. A primary device attributes reply ends the wait early.
     *
     * @param timeoutMs total timeout in milliseconds
     * @throws IOException if terminal I/O fails
     */
    public void query(int timeoutMs) throws IOException {
        if (queried) {
            return;
        }
        if (timeoutMs <= 0) {
            throw new IllegalArgumentException("timeoutMs must be positive");
        }
        queried = true;
        try {
            backend.writeRaw(QUERY);
        } catch (UnsupportedOperationException unsupported) {
            return;
        }
        backend.flush();
        collect(timeoutMs);
    }

    private void collect(int timeoutMs) throws IOException {
        long deadline = System.nanoTime() + timeoutMs * 1_000_000L;
        StringBuilder input = new StringBuilder();
        int start = -1;
        boolean pasting = false;
        // Bound both the wait and typeahead if a paste arrives before the replies.
        for (int i = 0; i < 4096 && !fenced; i++) {
            long left = deadline - System.nanoTime();
            if (left <= 0) {
                break;
            }
            int ch = backend.read((int) ((left + 999_999) / 1_000_000));
            if (ch < 0) {
                break;
            }
            if (ch == 27) {
                start = input.length();
            }
            input.appendCodePoint(ch);
            // A paste may contain literal mode replies or even a DA1 fence.
            if (ch == '~' && start >= 0) {
                String marker = pasting ? CSI + "201~" : CSI + "200~";
                if (input.indexOf(marker, start) == start) {
                    pasting = !pasting;
                }
                start = -1;
            }
            if (pasting) {
                continue;
            }
            // XTVERSION is DCS > | text ST; the ESC in ST is not a new CSI.
            if (ch == '\\' && start == input.length() - 2) {
                Matcher version = VERSION.matcher(input);
                if (version.find()) {
                    String reported = version.group(1);
                    terminalVersion = terminalVersion == null || terminalVersion.equals(reported) ? reported : "";
                    input.setLength(version.start());
                }
                start = -1;
            }
            if (start >= 0 && (ch == 'c' || ch == 'u' || ch == 'y' || ch == 't')) {
                Matcher match = REPLY.matcher(input).region(start, input.length());
                if (match.matches()) {
                    accept(match);
                    input.setLength(start);
                }
                start = -1;
            }
        }
        input.codePoints().forEach(pending::add);
    }

    private void accept(Matcher match) {
        if (match.group(1) != null) {
            fenced = true;
        } else if (match.group(2) != null) {
            int mode = Integer.parseInt(match.group(2));
            int state = Integer.parseInt(match.group(3));
            modes.merge(mode, state, (a, b) -> a.equals(b) ? a : 0);
        } else if (match.group(4) != null) {
            int h = Integer.parseInt(match.group(4));
            int w = Integer.parseInt(match.group(5));
            // A multiplexer and its client may disagree. Never guess which grid owns input.
            if (w == 0 || h == 0 || (cellWidth != 0 && (cellWidth != w || cellHeight != h))) {
                cellWidth = cellHeight = -1;
            } else {
                cellWidth = w;
                cellHeight = h;
            }
        } else {
            int flags = Integer.parseInt(match.group(6));
            keyboardFlags = keyboardFlags < 0 ? flags : keyboardFlags & flags;
        }
    }

    /**
     * Looks up one of the queried DEC modes (1016, 2026, 2027, 2048).
     * @param mode DEC private mode number
     * @return whether the terminal supports this mode
     */
    public Status mode(int mode) {
        Integer state = modes.get(mode);
        if (state == null) {
            return fenced ? Status.NOT_SUPPORTED : Status.NO_RESPONSE;
        }
        return state >= 1 && state <= 3 ? Status.SUPPORTED : Status.NOT_SUPPORTED;
    }

    /**
     * Checks whether a mode was already active before the probe.
     * @param mode DEC private mode number
     * @return true for set or permanently set
     */
    public boolean isSet(int mode) {
        int state = modes.getOrDefault(mode, 0);
        return state == 1 || state == 3;
    }

    /**
     * Returns the XTVERSION response for this terminal session.
     * @return terminal name and version, or an empty string if unavailable or inconsistent
     */
    public String terminalVersion() {
        return terminalVersion == null ? "" : terminalVersion;
    }

    /**
     * Returns the reported cell width.
     * @return pixels, or zero when unknown or inconsistent
     */
    public int cellWidth() {
        return Math.max(0, cellWidth);
    }

    /**
     * Returns the reported cell height.
     * @return pixels, or zero when unknown or inconsistent
     */
    public int cellHeight() {
        return Math.max(0, cellHeight);
    }

    /**
     * Returns the Kitty keyboard mode at the time of the query.
     * @return reported flags, or -1 if there was no report
     */
    public int keyboardFlags() {
        return keyboardFlags;
    }

    @Override
    public int read(int timeoutMs) throws IOException {
        return pending.isEmpty() ? backend.read(timeoutMs) : pending.remove();
    }

    @Override
    public int peek(int timeoutMs) throws IOException {
        return pending.isEmpty() ? backend.peek(timeoutMs) : pending.element();
    }
}
