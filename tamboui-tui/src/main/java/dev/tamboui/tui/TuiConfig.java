/*
 * Copyright TamboUI Contributors
 * SPDX-License-Identifier: MIT
 */
package dev.tamboui.tui;

import java.io.PrintStream;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ScheduledExecutorService;
import java.util.function.LongSupplier;

import dev.tamboui.terminal.Backend;
import dev.tamboui.terminal.BackendFactory;
import dev.tamboui.terminal.KeyboardProtocol;
import dev.tamboui.tui.bindings.BindingSets;
import dev.tamboui.tui.bindings.Bindings;
import dev.tamboui.tui.error.RenderErrorHandler;
import dev.tamboui.tui.error.RenderErrorHandlers;

/**
 * Configuration options for {@link TuiRunner}.
 */
public final class TuiConfig {

    /** Default poll timeout in milliseconds. */
    public static final int DEFAULT_POLL_TIMEOUT = 40;
    /** Default tick rate in milliseconds. */
    public static final int DEFAULT_TICK_TIMEOUT = 40;
    /**
     * Default grace period for resize events (250ms).
     * This ensures resize events are processed within a reasonable time even when ticks are disabled.
     */
    public static final int DEFAULT_RESIZE_GRACE_PERIOD = 250;
    private final boolean rawMode;
    private final boolean alternateScreen;
    private final boolean hideCursor;
    private final boolean mouseCapture;
    private final boolean mouseMotion;
    private final boolean bracketedPaste;
    private final Duration pollTimeout;
    private final Duration tickRate;
    private final Duration resizeGracePeriod;
    private final boolean shutdownHook;
    private final Bindings bindings;
    private final RenderErrorHandler errorHandler;
    private final PrintStream errorOutput;
    private final boolean fpsOverlayEnabled;
    private final List<PostRenderProcessor> postRenderProcessors;
    private final Backend backend;
    private final ScheduledExecutorService scheduler;
    private final ClassLoader backendClassLoader;
    private final KeyboardProtocol keyboardProtocol;
    private final LongSupplier timeSource;

    /**
     * Creates a new TUI configuration with the specified options.
     * <p>
     * Prefer using {@link #builder()} or {@link #defaults()} instead of this constructor.
     *
     * @param rawMode whether to enable raw terminal mode
     * @param alternateScreen whether to use the alternate screen buffer
     * @param hideCursor whether to hide the cursor
     * @param mouseCapture whether to capture mouse events
     * @param bracketedPaste whether to enable bracketed paste mode
     * @param pollTimeout timeout for polling events
     * @param tickRate interval between tick events, or null to disable
     * @param resizeGracePeriod grace period for resize events, or null to disable
     * @param shutdownHook whether to register a JVM shutdown hook
     * @param bindings the key/mouse bindings for semantic actions
     * @param errorHandler the handler for render errors
     * @param errorOutput the output stream for error logging
     * @param fpsOverlayEnabled whether to show the FPS overlay
     * @param postRenderProcessors list of post-render processors
     * @param backend the backend to use (optional)
     * @param scheduler external scheduler to use, or null to create an internal one
     */
    public TuiConfig(
            boolean rawMode,
            boolean alternateScreen,
            boolean hideCursor,
            boolean mouseCapture,
            boolean bracketedPaste,
            Duration pollTimeout,
            Duration tickRate,
            Duration resizeGracePeriod,
            boolean shutdownHook,
            Bindings bindings,
            RenderErrorHandler errorHandler,
            PrintStream errorOutput,
            boolean fpsOverlayEnabled,
            List<PostRenderProcessor> postRenderProcessors,
            Backend backend,
            ScheduledExecutorService scheduler
    ) {
        this(rawMode, alternateScreen, hideCursor, mouseCapture, false, bracketedPaste, pollTimeout, tickRate,
                resizeGracePeriod, shutdownHook, bindings, errorHandler, errorOutput, fpsOverlayEnabled,
                postRenderProcessors, backend, scheduler, null, null);
    }

    /**
     * Creates a new TUI configuration with the specified options, including an explicit
     * classloader for backend discovery.
     * <p>
     * Prefer using {@link #builder()} or {@link #defaults()} instead of this constructor.
     *
     * @param rawMode whether to enable raw terminal mode
     * @param alternateScreen whether to use the alternate screen buffer
     * @param hideCursor whether to hide the cursor
     * @param mouseCapture whether to capture mouse events
     * @param mouseMotion whether to also capture bare mouse motion (hover) events
     * @param bracketedPaste whether to enable bracketed paste mode
     * @param pollTimeout timeout for polling events
     * @param tickRate interval between tick events, or null to disable
     * @param resizeGracePeriod grace period for resize events, or null to disable
     * @param shutdownHook whether to register a JVM shutdown hook
     * @param bindings the key/mouse bindings for semantic actions
     * @param errorHandler the handler for render errors
     * @param errorOutput the output stream for error logging
     * @param fpsOverlayEnabled whether to show the FPS overlay
     * @param postRenderProcessors list of post-render processors
     * @param backend the backend to use (optional)
     * @param scheduler external scheduler to use, or null to create an internal one
     * @param backendClassLoader classloader used exclusively for backend discovery, or null for the default
     */
    public TuiConfig(
            boolean rawMode,
            boolean alternateScreen,
            boolean hideCursor,
            boolean mouseCapture,
            boolean mouseMotion,
            boolean bracketedPaste,
            Duration pollTimeout,
            Duration tickRate,
            Duration resizeGracePeriod,
            boolean shutdownHook,
            Bindings bindings,
            RenderErrorHandler errorHandler,
            PrintStream errorOutput,
            boolean fpsOverlayEnabled,
            List<PostRenderProcessor> postRenderProcessors,
            Backend backend,
            ScheduledExecutorService scheduler,
            ClassLoader backendClassLoader
    ) {
        this(rawMode, alternateScreen, hideCursor, mouseCapture, mouseMotion, bracketedPaste, pollTimeout, tickRate,
                resizeGracePeriod, shutdownHook, bindings, errorHandler, errorOutput, fpsOverlayEnabled,
                postRenderProcessors, backend, scheduler, backendClassLoader, KeyboardProtocol.AUTO, null);
    }

    /**
     * Creates a new TUI configuration with all options including keyboard protocol.
     *
     * @param rawMode whether to enable raw terminal mode
     * @param alternateScreen whether to use the alternate screen buffer
     * @param hideCursor whether to hide the cursor
     * @param mouseCapture whether to capture mouse events
     * @param mouseMotion whether to also capture bare mouse motion (hover) events
     * @param bracketedPaste whether to enable bracketed paste mode
     * @param pollTimeout timeout for polling events
     * @param tickRate interval between tick events, or null to disable
     * @param resizeGracePeriod grace period for resize events, or null to disable
     * @param shutdownHook whether to register a JVM shutdown hook
     * @param bindings the key/mouse bindings for semantic actions
     * @param errorHandler the handler for render errors
     * @param errorOutput the output stream for error logging
     * @param fpsOverlayEnabled whether to show the FPS overlay
     * @param postRenderProcessors list of post-render processors
     * @param backend the backend to use (optional)
     * @param scheduler external scheduler to use, or null to create an internal one
     * @param backendClassLoader classloader used exclusively for backend discovery, or null for the default
     * @param keyboardProtocol keyboard protocol mode
     */
    public TuiConfig(
            boolean rawMode,
            boolean alternateScreen,
            boolean hideCursor,
            boolean mouseCapture,
            boolean mouseMotion,
            boolean bracketedPaste,
            Duration pollTimeout,
            Duration tickRate,
            Duration resizeGracePeriod,
            boolean shutdownHook,
            Bindings bindings,
            RenderErrorHandler errorHandler,
            PrintStream errorOutput,
            boolean fpsOverlayEnabled,
            List<PostRenderProcessor> postRenderProcessors,
            Backend backend,
            ScheduledExecutorService scheduler,
            ClassLoader backendClassLoader,
            KeyboardProtocol keyboardProtocol
    ) {
        this(rawMode, alternateScreen, hideCursor, mouseCapture, mouseMotion, bracketedPaste, pollTimeout, tickRate,
                resizeGracePeriod, shutdownHook, bindings, errorHandler, errorOutput, fpsOverlayEnabled,
                postRenderProcessors, backend, scheduler, backendClassLoader, keyboardProtocol, null);
    }

    /**
     * Creates a new TUI configuration with all options, including keyboard protocol and a pluggable time source.
     * <p>
     * Prefer using {@link #builder()} or {@link #defaults()} instead of this constructor.
     *
     * @param rawMode whether to enable raw terminal mode
     * @param alternateScreen whether to use the alternate screen buffer
     * @param hideCursor whether to hide the cursor
     * @param mouseCapture whether to capture mouse events
     * @param mouseMotion whether to also capture bare mouse motion (hover) events
     * @param bracketedPaste whether to enable bracketed paste mode
     * @param pollTimeout timeout for polling events
     * @param tickRate interval between tick events, or null to disable
     * @param resizeGracePeriod grace period for resize events, or null to disable
     * @param shutdownHook whether to register a JVM shutdown hook
     * @param bindings the key/mouse bindings for semantic actions
     * @param errorHandler the handler for render errors
     * @param errorOutput the output stream for error logging
     * @param fpsOverlayEnabled whether to show the FPS overlay
     * @param postRenderProcessors list of post-render processors
     * @param backend the backend to use (optional)
     * @param scheduler external scheduler to use, or null to create an internal one
     * @param backendClassLoader classloader used exclusively for backend discovery, or null for the default
     * @param keyboardProtocol keyboard protocol mode
     * @param timeSource monotonic time source returning nanoseconds, or null for {@link System#nanoTime()}
     */
    public TuiConfig(
            boolean rawMode,
            boolean alternateScreen,
            boolean hideCursor,
            boolean mouseCapture,
            boolean mouseMotion,
            boolean bracketedPaste,
            Duration pollTimeout,
            Duration tickRate,
            Duration resizeGracePeriod,
            boolean shutdownHook,
            Bindings bindings,
            RenderErrorHandler errorHandler,
            PrintStream errorOutput,
            boolean fpsOverlayEnabled,
            List<PostRenderProcessor> postRenderProcessors,
            Backend backend,
            ScheduledExecutorService scheduler,
            ClassLoader backendClassLoader,
            KeyboardProtocol keyboardProtocol,
            LongSupplier timeSource
    ) {
        this.rawMode = rawMode;
        this.alternateScreen = alternateScreen;
        this.hideCursor = hideCursor;
        this.mouseCapture = mouseCapture;
        this.mouseMotion = mouseMotion;
        this.bracketedPaste = bracketedPaste;
        this.pollTimeout = pollTimeout;
        this.tickRate = tickRate;
        this.resizeGracePeriod = resizeGracePeriod;
        this.shutdownHook = shutdownHook;
        this.bindings = bindings;
        this.errorHandler = errorHandler;
        this.errorOutput = errorOutput;
        this.fpsOverlayEnabled = fpsOverlayEnabled;
        this.postRenderProcessors = postRenderProcessors != null
                ? Collections.unmodifiableList(new ArrayList<>(postRenderProcessors))
                : Collections.emptyList();
        this.backend = backend;
        this.scheduler = scheduler;
        this.backendClassLoader = backendClassLoader;
        this.keyboardProtocol = keyboardProtocol != null ? keyboardProtocol : KeyboardProtocol.AUTO;
        this.timeSource = timeSource != null ? timeSource : System::nanoTime;
    }

    /**
     * Returns the default configuration.
     * <p>
     * By default, tick events are generated every 100ms to ensure periodic UI refresh.
     * Use {@link Builder#noTick()} to disable automatic ticking.
     *
     * @return the default TUI configuration
     */
    public static TuiConfig defaults() {
        return new TuiConfig(
                true,                        // rawMode
                true,                        // alternateScreen
                true,                        // hideCursor
                false,                       // mouseCapture
                false,                       // mouseMotion
                false,                       // bracketedPaste
                Duration.ofMillis(DEFAULT_POLL_TIMEOUT),      // pollTimeout
                Duration.ofMillis(DEFAULT_TICK_TIMEOUT),      // tickRate
                Duration.ofMillis(DEFAULT_RESIZE_GRACE_PERIOD),  // resizeGracePeriod
                true,                        // shutdownHook
                BindingSets.defaults(),      // bindings
                RenderErrorHandlers.displayAndQuit(),  // errorHandler
                System.err,                  // errorOutput
                false,                       // fpsOverlayEnabled
                Collections.emptyList(),     // postRenderProcessors
                null,                          // backend (allows for lazy backend creation)
                null,                        // scheduler
                null                         // backendClassLoader
            );
    }

    /**
     * Returns a configuration suitable for animated applications.
     *
     * @param tickRate the interval between tick events (e.g., Duration.ofMillis(16) for ~60fps)
     * @return configuration with ticks enabled
     */
    public static TuiConfig withAnimation(Duration tickRate) {
        return builder().tickRate(tickRate).build();
    }

    /**
     * Returns a new builder with default values.
     *
     * @return a new builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Returns true if tick events are enabled.
     *
     * @return true if tick rate is configured
     */
    public boolean ticksEnabled() {
        return tickRate != null;
    }

    /**
     * Returns whether raw mode is enabled.
     *
     * @return true if raw mode is enabled
     */
    public boolean rawMode() {
        return rawMode;
    }

    /**
     * Returns whether the alternate screen buffer is used.
     *
     * @return true if the alternate screen buffer is used
     */
    public boolean alternateScreen() {
        return alternateScreen;
    }

    /**
     * Returns whether the cursor should be hidden.
     *
     * @return true if the cursor is hidden
     */
    public boolean hideCursor() {
        return hideCursor;
    }

    /**
     * Returns whether mouse capture is enabled.
     *
     * @return true if mouse capture is enabled
     */
    public boolean mouseCapture() {
        return mouseCapture;
    }

    /**
     * Returns whether bare mouse motion (hover) capture is enabled.
     * <p>
     * When enabled together with {@link #mouseCapture()}, the backend requests
     * any-event tracking so motion with no button held is delivered as
     * {@code MouseEventKind.MOVE}. Disabled by default, since motion events fire
     * for every terminal cell the cursor crosses.
     *
     * @return true if mouse motion capture is enabled
     */
    public boolean mouseMotion() {
        return mouseMotion;
    }

    /**
     * Returns whether bracketed paste mode is enabled.
     * <p>
     * When enabled, pasted text containing control characters such as Tab is
     * delivered as a single {@link dev.tamboui.tui.event.PasteEvent} rather than
     * individual key events. Disabled by default.
     *
     * @return true if bracketed paste mode is enabled
     */
    public boolean bracketedPaste() {
        return bracketedPaste;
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
     * Returns the tick interval, or null if ticks are disabled.
     *
     * @return the tick rate duration, or null
     */
    public Duration tickRate() {
        return tickRate;
    }

    /**
     * Returns the resize grace period.
     * <p>
     * This defines the maximum time before resize events are processed,
     * ensuring the UI redraws promptly on terminal resize even when
     * ticks are disabled or have a long interval.
     *
     * @return the resize grace period, or null to use the poll timeout
     */
    public Duration resizeGracePeriod() {
        return resizeGracePeriod;
    }

    /**
     * Returns whether a shutdown hook is registered to restore the terminal.
     *
     * @return true if a shutdown hook is registered
     */
    public boolean shutdownHook() {
        return shutdownHook;
    }

    /**
     * Returns the bindings used for semantic action matching.
     *
     * @return the configured bindings
     * @see BindingSets
     */
    public Bindings bindings() {
        return bindings;
    }

    /**
     * Returns the error handler for render errors.
     *
     * @return the error handler
     * @see RenderErrorHandler
     */
    public RenderErrorHandler errorHandler() {
        return errorHandler;
    }

    /**
     * Returns the output stream for error logging.
     * <p>
     * This stream is used to log fatal errors when the TUI has captured
     * standard streams and stack traces would otherwise be invisible.
     *
     * @return the error output stream
     */
    public PrintStream errorOutput() {
        return errorOutput;
    }

    /**
     * Returns whether the FPS overlay is enabled.
     *
     * @return true if FPS overlay is enabled
     */
    public boolean fpsOverlayEnabled() {
        return fpsOverlayEnabled;
    }

    /**
     * Returns the list of post-render processors.
     * <p>
     * Processors are called in order after the main renderer completes.
     *
     * @return an unmodifiable list of post-render processors
     */
    public List<PostRenderProcessor> postRenderProcessors() {
        return postRenderProcessors;
    }

    /**
     * Returns the configured backend, or null if not set.
     * <p>
     * If null, a backend will be created using {@link BackendFactory#create()}
     * when the TUI is started.
     *
     * @return the configured backend, or null
     */
    public Backend backend() {
        return backend;
    }

    /**
     * Returns the classloader used exclusively for backend discovery, or null for the default.
     * <p>
     * When null, a backend will be discovered using the default candidate classloaders (see
     * {@link BackendFactory#create()}). When non-null, discovery uses only this classloader.
     * Ignored when an explicit {@link #backend()} is set.
     *
     * @return the backend discovery classloader, or null
     */
    public ClassLoader backendClassLoader() {
        return backendClassLoader;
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
     * Returns the keyboard protocol mode.
     *
     * @return the keyboard protocol mode (never null)
     */
    public KeyboardProtocol keyboardProtocol() {
        return keyboardProtocol != null ? keyboardProtocol : KeyboardProtocol.AUTO;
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
        Builder b = new Builder();
        b.rawMode = rawMode;
        b.alternateScreen = alternateScreen;
        b.hideCursor = hideCursor;
        b.mouseCapture = mouseCapture;
        b.mouseMotion = mouseMotion;
        b.bracketedPaste = bracketedPaste;
        b.pollTimeout = pollTimeout;
        b.tickRate = tickRate;
        b.resizeGracePeriod = resizeGracePeriod;
        b.shutdownHook = shutdownHook;
        b.bindings = bindings;
        b.errorHandler = errorHandler;
        b.errorOutput = errorOutput;
        b.fpsOverlayEnabled = fpsOverlayEnabled;
        b.postRenderProcessors.addAll(postRenderProcessors);
        b.backend = backend;
        b.scheduler = scheduler;
        b.backendClassLoader = backendClassLoader;
        b.keyboardProtocol = keyboardProtocol;
        b.timeSource = timeSource;
        return b;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TuiConfig)) {
            return false;
        }
        TuiConfig that = (TuiConfig) o;
        return rawMode == that.rawMode
                && alternateScreen == that.alternateScreen
                && hideCursor == that.hideCursor
                && mouseCapture == that.mouseCapture
                && mouseMotion == that.mouseMotion
                && bracketedPaste == that.bracketedPaste
                && pollTimeout.equals(that.pollTimeout)
                && (tickRate != null ? tickRate.equals(that.tickRate) : that.tickRate == null)
                && (resizeGracePeriod != null ? resizeGracePeriod.equals(that.resizeGracePeriod) : that.resizeGracePeriod == null)
                && bindings.equals(that.bindings)
                && fpsOverlayEnabled == that.fpsOverlayEnabled
                && Objects.equals(backend, that.backend)
                && keyboardProtocol == that.keyboardProtocol
                && Objects.equals(timeSource, that.timeSource);
    }

    @Override
    public int hashCode() {
        int result = Boolean.hashCode(rawMode);
        result = 31 * result + Boolean.hashCode(alternateScreen);
        result = 31 * result + Boolean.hashCode(hideCursor);
        result = 31 * result + Boolean.hashCode(mouseCapture);
        result = 31 * result + Boolean.hashCode(mouseMotion);
        result = 31 * result + Boolean.hashCode(bracketedPaste);
        result = 31 * result + pollTimeout.hashCode();
        result = 31 * result + (tickRate != null ? tickRate.hashCode() : 0);
        result = 31 * result + (resizeGracePeriod != null ? resizeGracePeriod.hashCode() : 0);
        result = 31 * result + bindings.hashCode();
        result = 31 * result + Boolean.hashCode(fpsOverlayEnabled);
        result = 31 * result + Objects.hashCode(backend);
        result = 31 * result + keyboardProtocol.hashCode();
        result = 31 * result + Objects.hashCode(timeSource);
        return result;
    }

    @Override
    public String toString() {
        return String.format(
                "TuiConfig[rawMode=%s, alternateScreen=%s, hideCursor=%s, mouseCapture=%s, mouseMotion=%s, pollTimeout=%s, tickRate=%s, resizeGracePeriod=%s, shutdownHook=%s, bindings=%s, fpsOverlayEnabled=%s, keyboardProtocol=%s]",
                rawMode,
                alternateScreen,
                hideCursor,
                mouseCapture,
                mouseMotion,
                pollTimeout,
                tickRate,
                resizeGracePeriod,
                shutdownHook,
                bindings,
                fpsOverlayEnabled,
                keyboardProtocol
        );
    }

    /**
     * Builder for {@link TuiConfig}.
     */
    public static final class Builder {
        private boolean rawMode = true;
        private boolean alternateScreen = true;
        private boolean hideCursor = true;
        private boolean mouseCapture = false;
        private boolean mouseMotion = false;
        private boolean bracketedPaste = false;
        private Duration pollTimeout = Duration.ofMillis(DEFAULT_POLL_TIMEOUT);
        private Duration tickRate = Duration.ofMillis(DEFAULT_POLL_TIMEOUT);
        private Duration resizeGracePeriod = Duration.ofMillis(DEFAULT_RESIZE_GRACE_PERIOD);
        private boolean shutdownHook = true;
        private Bindings bindings = BindingSets.defaults();
        private RenderErrorHandler errorHandler = RenderErrorHandlers.displayAndQuit();
        private PrintStream errorOutput = System.err;
        private boolean fpsOverlayEnabled = false;
        private final List<PostRenderProcessor> postRenderProcessors = new ArrayList<>();
        private Backend backend;
        private ScheduledExecutorService scheduler;
        private ClassLoader backendClassLoader;
        private KeyboardProtocol keyboardProtocol = KeyboardProtocol.AUTO;
        private LongSupplier timeSource = System::nanoTime;

        private Builder() {
        }

        /**
         * Sets the backend to use.
         * <p>
         * If not set, a backend will be created using {@link BackendFactory#create()}.
         *
         * @param backend the backend to use
         * @return this builder
         */
        public Builder backend(Backend backend) {
            this.backend = backend;
            return this;
        }

        /**
         * Sets the classloader used exclusively for backend discovery.
         * <p>
         * When non-null, backend discovery uses only this classloader, which is useful for
         * embedders (fat-jars, containers, app servers) where the thread-context classloader
         * cannot see the bundled backend. Ignored when an explicit {@link #backend(Backend)}
         * is set. Defaults to null (use the default candidate classloaders).
         *
         * @param backendClassLoader the classloader to use for discovery, or null for the default
         * @return this builder
         */
        public Builder backendClassLoader(ClassLoader backendClassLoader) {
            this.backendClassLoader = backendClassLoader;
            return this;
        }

        /**
         * Sets whether to register a JVM shutdown hook for cleanup.
         *
         * @param shutdownHook true to register a shutdown hook
         * @return this builder
         */
        public Builder shutdownHook(boolean shutdownHook) {
            this.shutdownHook = shutdownHook;
            return this;
        }

        /**
         * Sets whether to enable raw mode.
         *
         * @param rawMode true to enable raw mode
         * @return this builder
         */
        public Builder rawMode(boolean rawMode) {
            this.rawMode = rawMode;
            return this;
        }

        /**
         * Sets whether to use alternate screen buffer.
         *
         * @param alternateScreen true to use alternate screen
         * @return this builder
         */
        public Builder alternateScreen(boolean alternateScreen) {
            this.alternateScreen = alternateScreen;
            return this;
        }

        /**
         * Sets whether to hide the cursor.
         *
         * @param hideCursor true to hide the cursor
         * @return this builder
         */
        public Builder hideCursor(boolean hideCursor) {
            this.hideCursor = hideCursor;
            return this;
        }

        /**
         * Sets whether to capture mouse events.
         *
         * @param mouseCapture true to enable mouse capture
         * @return this builder
         */
        public Builder mouseCapture(boolean mouseCapture) {
            this.mouseCapture = mouseCapture;
            return this;
        }

        /**
         * Sets whether to capture bare mouse motion (hover) events.
         * <p>
         * Has effect only when {@link #mouseCapture(boolean)} is also enabled.
         * When on, the backend requests any-event tracking so motion with no
         * button held is delivered as {@code MouseEventKind.MOVE}. Disabled by
         * default, since it generates an event for every terminal cell the cursor
         * crosses.
         *
         * @param mouseMotion true to enable mouse motion (hover) capture
         * @return this builder
         */
        public Builder mouseMotion(boolean mouseMotion) {
            this.mouseMotion = mouseMotion;
            return this;
        }

        /**
         * Sets whether to enable bracketed paste mode.
         * <p>
         * When enabled, pasted text containing control characters such as Tab is
         * delivered as a single {@link dev.tamboui.tui.event.PasteEvent} rather than
         * individual key events.
         *
         * @param bracketedPaste true to enable bracketed paste mode
         * @return this builder
         */
        public Builder bracketedPaste(boolean bracketedPaste) {
            this.bracketedPaste = bracketedPaste;
            return this;
        }

        /**
         * Sets the timeout for polling events.
         *
         * @param pollTimeout poll timeout duration (non-null)
         * @return this builder
         */
        public Builder pollTimeout(Duration pollTimeout) {
            this.pollTimeout = pollTimeout != null ? pollTimeout : Duration.ofMillis(DEFAULT_POLL_TIMEOUT);
            return this;
        }

        /**
         * Sets the interval between tick events.
         * Set to null to disable tick events.
         *
         * @param tickRate the tick interval (e.g., Duration.ofMillis(16) for ~60fps)
         * @return this builder
         */
        public Builder tickRate(Duration tickRate) {
            this.tickRate = tickRate;
            return this;
        }

        /**
         * Disables automatic tick events.
         * <p>
         * Use this for purely event-driven UIs that only need to refresh on user input.
         *
         * @return this builder
         */
        public Builder noTick() {
            this.tickRate = null;
            return this;
        }

        /**
         * Sets the resize grace period.
         * <p>
         * This defines the maximum time before resize events are processed,
         * ensuring the UI redraws promptly on terminal resize even when
         * ticks are disabled or have a long interval.
         * <p>
         * Default is {@value #DEFAULT_RESIZE_GRACE_PERIOD}ms.
         *
         * @param resizeGracePeriod the grace period, or null to disable automatic resize handling
         * @return this builder
         */
        public Builder resizeGracePeriod(Duration resizeGracePeriod) {
            this.resizeGracePeriod = resizeGracePeriod;
            return this;
        }

        /**
         * Sets the bindings for semantic action matching.
         * <p>
         * Use predefined binding sets from {@link BindingSets}:
         * <ul>
         *   <li>{@link BindingSets#standard()} - Arrow keys only (default)</li>
         *   <li>{@link BindingSets#vim()} - Vim-style navigation (hjkl)</li>
         *   <li>{@link BindingSets#emacs()} - Emacs-style navigation (Ctrl+n/p/f/b)</li>
         *   <li>{@link BindingSets#intellij()} - IntelliJ IDEA-style</li>
         *   <li>{@link BindingSets#vscode()} - VS Code-style</li>
         * </ul>
         *
         * @param bindings the bindings to use
         * @return this builder
         */
        public Builder bindings(Bindings bindings) {
            this.bindings = bindings != null ? bindings : BindingSets.defaults();
            return this;
        }

        /**
         * Sets the error handler for render errors.
         * <p>
         * The handler is invoked when an exception occurs during rendering.
         * Use factory methods from {@link RenderErrorHandlers} for common behaviors.
         *
         * @param errorHandler the error handler to use
         * @return this builder
         * @see RenderErrorHandlers
         */
        public Builder errorHandler(RenderErrorHandler errorHandler) {
            this.errorHandler = errorHandler != null ? errorHandler : RenderErrorHandlers.displayAndQuit();
            return this;
        }

        /**
         * Sets the output stream for error logging.
         * <p>
         * This stream is used to log fatal errors when the TUI has captured
         * standard streams. Defaults to {@code System.err}.
         *
         * @param errorOutput the error output stream
         * @return this builder
         */
        public Builder errorOutput(PrintStream errorOutput) {
            this.errorOutput = errorOutput != null ? errorOutput : System.err;
            return this;
        }

        /**
         * Enables or disables the FPS overlay.
         *
         * @param enabled true to enable the FPS overlay
         * @return this builder
         */
        public Builder fpsOverlay(boolean enabled) {
            this.fpsOverlayEnabled = enabled;
            return this;
        }

        /**
         * Adds a post-render processor.
         * <p>
         * Post-render processors are called after each frame is rendered,
         * allowing for effects, overlays, or other post-processing.
         * Processors are called in the order they are added.
         *
         * @param processor the processor to add
         * @return this builder
         */
        public Builder postRenderProcessor(PostRenderProcessor processor) {
            if (processor != null) {
                this.postRenderProcessors.add(processor);
            }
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
         * Defaults to {@link System#nanoTime()}. A custom time source can be used to
         * make tick cadence and animation progression completely deterministic in
         * tests, recordings, or SVG exports.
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
         * @return the constructed TuiConfig
         */
        public TuiConfig build() {
            return new TuiConfig(
                    rawMode,
                    alternateScreen,
                    hideCursor,
                    mouseCapture,
                    mouseMotion,
                    bracketedPaste,
                    pollTimeout,
                    tickRate,
                    resizeGracePeriod,
                    shutdownHook,
                    bindings,
                    errorHandler,
                    errorOutput,
                    fpsOverlayEnabled,
                    postRenderProcessors,
                    backend,
                    scheduler,
                    backendClassLoader,
                    keyboardProtocol,
                    timeSource
            );
        }
    }
}
