/*
 * Copyright TamboUI Contributors
 * SPDX-License-Identifier: MIT
 */
package dev.tamboui.tui;

import java.time.Duration;
import java.util.concurrent.ScheduledExecutorService;
import java.util.function.LongSupplier;

import dev.tamboui.terminal.KeyboardProtocol;
import dev.tamboui.tui.bindings.BindingSets;
import dev.tamboui.tui.bindings.Bindings;

/**
 * Configuration options for {@link InlineTuiRunner}.
 * <p>
 * Unlike {@link TuiConfig}, this configuration is tailored for inline displays
 * that stay within the normal terminal flow (no alternate screen, cursor stays visible).
 *
 * <pre>{@code
 * InlineTuiConfig config = InlineTuiConfig.builder(4)
 *     .tickRate(Duration.ofMillis(50))  // For animations
 *     .clearOnClose(true)
 *     .build();
 * }</pre>
 *
 * @see InlineTuiRunner
 */
public final class InlineTuiConfig {

    /**
     * Default poll timeout for reading events (40ms).
     */
    public static final int DEFAULT_POLL_TIMEOUT = 40;

    /**
     * Default tick rate for animations (40ms, ~25fps).
     */
    public static final int DEFAULT_TICK_RATE = 40;

    private final int height;
    private final Duration tickRate;
    private final Duration pollTimeout;
    private final boolean clearOnClose;
    private final boolean bracketedPaste;
    private final Bindings bindings;
    private final ScheduledExecutorService scheduler;
    private final KeyboardProtocol keyboardProtocol;
    private final LongSupplier timeSource;

    private InlineTuiConfig(int height, Duration tickRate, Duration pollTimeout,
                            boolean clearOnClose, boolean bracketedPaste, Bindings bindings,
                            ScheduledExecutorService scheduler, KeyboardProtocol keyboardProtocol) {
        this(height, tickRate, pollTimeout, clearOnClose, bracketedPaste, bindings, scheduler, keyboardProtocol, null);
    }

    private InlineTuiConfig(int height, Duration tickRate, Duration pollTimeout,
                            boolean clearOnClose, boolean bracketedPaste, Bindings bindings,
                            ScheduledExecutorService scheduler, KeyboardProtocol keyboardProtocol,
                            LongSupplier timeSource) {
        this.height = height;
        this.tickRate = tickRate;
        this.pollTimeout = pollTimeout;
        this.clearOnClose = clearOnClose;
        this.bracketedPaste = bracketedPaste;
        this.bindings = bindings;
        this.scheduler = scheduler;
        this.keyboardProtocol = keyboardProtocol != null ? keyboardProtocol : KeyboardProtocol.AUTO;
        this.timeSource = timeSource != null ? timeSource : System::nanoTime;
    }

    /**
     * Creates a default configuration for the given height.
     * <p>
     * Defaults:
     * <ul>
     *   <li>Tick rate: 40ms (~25fps, suitable for animations)</li>
     *   <li>Poll timeout: 40ms</li>
     *   <li>Clear on close: false</li>
     *   <li>Bindings: defaults</li>
     * </ul>
     *
     * @param height the number of lines for the inline display
     * @return a new configuration with defaults
     */
    public static InlineTuiConfig defaults(int height) {
        return new InlineTuiConfig(
                height,
                Duration.ofMillis(DEFAULT_TICK_RATE),
                Duration.ofMillis(DEFAULT_POLL_TIMEOUT),
                false,
                false,
                BindingSets.defaults(),
                null,
                KeyboardProtocol.AUTO
        );
    }

    /**
     * Returns a builder for creating custom configurations.
     *
     * @param height the number of lines for the inline display
     * @return a new builder
     */
    public static Builder builder(int height) {
        return new Builder(height);
    }

    /**
     * Returns the height of the inline display in lines.
     *
     * @return the display height
     */
    public int height() {
        return height;
    }

    /**
     * Returns the tick interval for animations.
     *
     * @return the tick interval, or null if ticks are disabled
     */
    public Duration tickRate() {
        return tickRate;
    }

    /**
     * Returns whether tick events are enabled.
     *
     * @return true if ticks are enabled
     */
    public boolean ticksEnabled() {
        return tickRate != null;
    }

    /**
     * Returns the poll timeout for reading events.
     *
     * @return the poll timeout duration
     */
    public Duration pollTimeout() {
        return pollTimeout;
    }

    /**
     * Returns whether the display should be cleared when closed.
     *
     * @return true to clear on close
     */
    public boolean clearOnClose() {
        return clearOnClose;
    }

    /**
     * Returns whether bracketed paste mode is enabled.
     *
     * @return true if bracketed paste mode is enabled
     */
    public boolean bracketedPaste() {
        return bracketedPaste;
    }

    /**
     * Returns the key bindings for semantic action matching.
     *
     * @return the bindings
     */
    public Bindings bindings() {
        return bindings;
    }

    /**
     * Returns the keyboard protocol mode.
     *
     * @return the keyboard protocol mode
     */
    public KeyboardProtocol keyboardProtocol() {
        return keyboardProtocol != null ? keyboardProtocol : KeyboardProtocol.AUTO;
    }

    /**
     * Returns the externally-managed scheduler, or null if the runner should create its own.
     * <p>
     * When an external scheduler is provided, the runner will NOT shut it down on close -
     * the caller retains ownership and is responsible for its lifecycle.
     *
     * @return the external scheduler, or null to use an internally-managed one
     */
    public ScheduledExecutorService scheduler() {
        return scheduler;
    }

    /**
     * Returns the monotonic time source used to drive ticks and animation clocks.
     * <p>
     * Defaults to {@link System#nanoTime()}.
     *
     * @return the time source returning nanoseconds
     */
    public LongSupplier timeSource() {
        return timeSource;
    }

    /**
     * Returns a builder pre-populated with this config's values.
     * <p>
     * This is useful for creating a modified copy of an existing config.
     *
     * @return a new builder initialized with this config's values
     */
    public Builder toBuilder() {
        Builder b = new Builder(height);
        b.tickRate = tickRate;
        b.pollTimeout = pollTimeout;
        b.clearOnClose = clearOnClose;
        b.bracketedPaste = bracketedPaste;
        b.bindings = bindings;
        b.scheduler = scheduler;
        b.keyboardProtocol = keyboardProtocol;
        b.timeSource = timeSource;
        return b;
    }

    @Override
    public String toString() {
        return String.format(
                "InlineTuiConfig[height=%d, tickRate=%s, pollTimeout=%s, clearOnClose=%s, keyboardProtocol=%s]",
                height, tickRate, pollTimeout, clearOnClose, keyboardProtocol);
    }

    /**
     * Builder for {@link InlineTuiConfig}.
     */
    public static final class Builder {
        private final int height;
        private Duration tickRate = Duration.ofMillis(DEFAULT_TICK_RATE);
        private Duration pollTimeout = Duration.ofMillis(DEFAULT_POLL_TIMEOUT);
        private boolean clearOnClose = false;
        private boolean bracketedPaste = false;
        private Bindings bindings = BindingSets.defaults();
        private ScheduledExecutorService scheduler;
        private KeyboardProtocol keyboardProtocol = KeyboardProtocol.AUTO;
        private LongSupplier timeSource = System::nanoTime;

        private Builder(int height) {
            if (height <= 0) {
                throw new IllegalArgumentException("Height must be positive");
            }
            this.height = height;
        }

        /**
         * Sets the tick interval for animations.
         * <p>
         * A shorter interval provides smoother animations but uses more CPU.
         * Common values:
         * <ul>
         *   <li>16ms (~60fps) - very smooth</li>
         *   <li>40ms (~25fps) - good default</li>
         *   <li>100ms (~10fps) - simple progress updates</li>
         * </ul>
         *
         * @param tickRate the tick interval, or null to disable ticks
         * @return this builder
         */
        public Builder tickRate(Duration tickRate) {
            this.tickRate = tickRate;
            return this;
        }

        /**
         * Disables tick events.
         * <p>
         * Use this for purely event-driven inline UIs that don't need animations.
         *
         * @return this builder
         */
        public Builder noTick() {
            this.tickRate = null;
            return this;
        }

        /**
         * Sets the timeout for polling events.
         *
         * @param pollTimeout the poll timeout
         * @return this builder
         */
        public Builder pollTimeout(Duration pollTimeout) {
            this.pollTimeout = pollTimeout != null ? pollTimeout : Duration.ofMillis(DEFAULT_POLL_TIMEOUT);
            return this;
        }

        /**
         * Configures whether to clear the display when closed.
         * <p>
         * When true, the inline display area is cleared on close, leaving no trace.
         * When false (default), the final content remains visible.
         *
         * @param clearOnClose true to clear on close
         * @return this builder
         */
        public Builder clearOnClose(boolean clearOnClose) {
            this.clearOnClose = clearOnClose;
            return this;
        }

        /**
         * Sets whether to enable bracketed paste mode.
         *
         * @param bracketedPaste true to enable bracketed paste mode
         * @return this builder
         */
        public Builder bracketedPaste(boolean bracketedPaste) {
            this.bracketedPaste = bracketedPaste;
            return this;
        }

        /**
         * Sets the key bindings for semantic action matching.
         *
         * @param bindings the bindings to use
         * @return this builder
         */
        public Builder bindings(Bindings bindings) {
            this.bindings = bindings != null ? bindings : BindingSets.defaults();
            return this;
        }

        /**
         * Sets an externally-managed scheduler.
         * <p>
         * When an external scheduler is provided, the runner will NOT shut it down
         * on close - the caller retains ownership and is responsible for its lifecycle.
         * <p>
         * This is useful when multiple runners should share a single scheduler,
         * or when integrating with frameworks that manage their own thread pools.
         *
         * @param scheduler the scheduler to use, or null to create an internal one
         * @return this builder
         */
        public Builder scheduler(ScheduledExecutorService scheduler) {
            this.scheduler = scheduler;
            return this;
        }

        /**
         * Sets the keyboard protocol mode.
         * <p>
         * Defaults to {@link KeyboardProtocol#AUTO}, which enables progressive
         * enhancements with full backward compatibility.
         *
         * @param keyboardProtocol the keyboard protocol mode
         * @return this builder
         */
        public Builder keyboardProtocol(KeyboardProtocol keyboardProtocol) {
            this.keyboardProtocol = keyboardProtocol != null ? keyboardProtocol : KeyboardProtocol.AUTO;
            return this;
        }

        /**
         * Sets the monotonic time source used to drive ticks and animation clocks.
         * <p>
         * Defaults to {@link System#nanoTime()}.
         *
         * @param timeSource the time source returning nanoseconds, or null to use the default
         * @return this builder
         */
        public Builder timeSource(LongSupplier timeSource) {
            this.timeSource = timeSource != null ? timeSource : System::nanoTime;
            return this;
        }

        /**
         * Builds the configuration.
         *
         * @return a new InlineTuiConfig
         */
        public InlineTuiConfig build() {
            return new InlineTuiConfig(height, tickRate, pollTimeout, clearOnClose, bracketedPaste, bindings, scheduler, keyboardProtocol, timeSource);
        }
    }
}
