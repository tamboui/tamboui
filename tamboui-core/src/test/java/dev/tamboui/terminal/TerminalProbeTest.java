/*
 * Copyright TamboUI Contributors
 * SPDX-License-Identifier: MIT
 */
package dev.tamboui.terminal;

import java.io.IOException;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class TerminalProbeTest {
    @Test
    void sendsOneBatchAndStopsAtBareFence() throws IOException {
        TestBackend backend = input("\033[?1c!");
        TerminalProbe probe = new TerminalProbe(backend);
        assertThat(backend.rawOutput()).isEmpty();
        probe.query(200);
        probe.query(200);
        assertThat(backend.peek(1)).isEqualTo((int) '!');
        assertThat(backend.transcript()).containsExactly("\033[?u\033[?2026$p\033[?2027$p\033[?2048$p"
                + "\033[?1016$p\033[16t\033[>q\033[c");
        assertThat(probe.mode(2027)).isEqualTo(TerminalProbe.Status.NOT_SUPPORTED);
    }

    @Test
    void stopsAtFenceAndReplaysInterleavedInput() throws IOException {
        TestBackend backend = input("x\033[?2027;1$y\033[?0u\033[6;36;18t\033[?1016;2$y"
                + "\033[A\uD83D\uDD25\033[?1;2cy");
        TerminalProbe probe = new TerminalProbe(backend);
        probe.query(200);
        assertThat(probe.mode(2027)).isEqualTo(TerminalProbe.Status.SUPPORTED);
        assertThat(probe.isSet(2027)).isTrue();
        assertThat(probe.isSet(1016)).isFalse();
        assertThat(probe.mode(2048)).isEqualTo(TerminalProbe.Status.NOT_SUPPORTED);
        assertThat(probe.keyboardFlags()).isZero();
        assertThat(probe.cellWidth()).isEqualTo(18);
        assertThat(probe.cellHeight()).isEqualTo(36);
        assertThat(backend.peek(1)).isEqualTo((int) 'y');
        for (int c : "x\033[A\uD83D\uDD25y".codePoints().toArray()) {
            assertThat(probe.peek(1)).isEqualTo(c);
            assertThat(probe.read(1)).isEqualTo(c);
        }
    }

    @Test
    void distinguishesPermanentStatesAndMissingReplies() throws IOException {
        TerminalProbe probe = new TerminalProbe(input("\033[?2026;3$y\033[?2027;4$y\033[?2048;2$y"));
        probe.query(200);
        assertThat(probe.mode(2026)).isEqualTo(TerminalProbe.Status.SUPPORTED);
        assertThat(probe.isSet(2026)).isTrue();
        assertThat(probe.mode(2027)).isEqualTo(TerminalProbe.Status.NOT_SUPPORTED);
        assertThat(probe.isSet(2027)).isFalse();
        assertThat(probe.mode(2048)).isEqualTo(TerminalProbe.Status.SUPPORTED);
        assertThat(probe.isSet(2048)).isFalse();
        assertThat(probe.mode(1016)).isEqualTo(TerminalProbe.Status.NO_RESPONSE);
    }

    @Test
    void noRawOutputLeavesInputAlone() throws IOException {
        TerminalProbe probe = new TerminalProbe(new TestBackend(80, 24) {
            @Override
            public void writeRaw(byte[] data) {
                throw new UnsupportedOperationException();
            }

            @Override
            public int read(int timeoutMs) {
                throw new AssertionError("Should not wait for replies without a query");
            }
        });
        probe.query(200);
        assertThat(probe.mode(2027)).isEqualTo(TerminalProbe.Status.NO_RESPONSE);
    }

    @Test
    void versionReplyPreservesTypeaheadAndKeepsGeometryIndependent() throws IOException {
        TestBackend backend = input("a\033P>|kitty(0.51.1)\033\\b\033[6;16;8t\033[?1c");
        TerminalProbe probe = new TerminalProbe(backend);
        probe.query(200);
        assertThat(backend.rawOutput()).contains("\033[>q");
        assertThat(probe.terminalVersion()).isEqualTo("kitty(0.51.1)");
        assertThat(probe.read(1)).isEqualTo((int) 'a');
        assertThat(probe.read(1)).isEqualTo((int) 'b');
        assertThat(probe.read(1)).isEqualTo(-2);

        probe = new TerminalProbe(input("\033P>|rex\033\\\033P>|ghosttyfx\033\\\033P>|rex\033\\\033[6;16;8t\033[?1c"));
        probe.query(200);
        assertThat(probe.terminalVersion()).isEmpty();
        assertThat(probe.cellWidth()).isEqualTo(8);
        assertThat(probe.cellHeight()).isEqualTo(16);
    }

    @Test
    void timeoutKeepsPartialSequences() throws IOException {
        TerminalProbe probe = new TerminalProbe(input("\033[6;"));
        probe.query(200);
        assertThat(probe.mode(2026)).isEqualTo(TerminalProbe.Status.NO_RESPONSE);
        assertThat(probe.keyboardFlags()).isEqualTo(-1);
        assertThat(probe.read(1)).isEqualTo(27);
        assertThatIllegalArgumentException().isThrownBy(() -> new TerminalProbe(input("")).query(0));
    }

    @Test
    void conflictingRepliesDoNotPickAnArbitraryGrid() throws IOException {
        TerminalProbe probe = new TerminalProbe(input("\033[6;16;8t\033[6;36;18t\033[6;16;8t"
                + "\033[?1016;0$y\033[?1016;2$y\033[?1c"));
        probe.query(200);
        assertThat(probe.cellWidth()).isZero();
        assertThat(probe.cellHeight()).isZero();
        assertThat(probe.mode(1016)).isEqualTo(TerminalProbe.Status.NOT_SUPPORTED);
    }

    private TestBackend input(String data) {
        return new TestBackend(80, 24) {
            private final int[] chars = data.codePoints().toArray();
            private int index;

            @Override
            public int read(int timeoutMs) {
                return index < chars.length ? chars[index++] : -2;
            }

            @Override
            public int peek(int timeoutMs) {
                return index < chars.length ? chars[index] : -2;
            }
        };
    }
}
