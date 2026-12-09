package dev.tamboui.toolkit.element;

import java.time.Duration;
import java.util.Arrays;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import dev.tamboui.buffer.Buffer;
import dev.tamboui.css.engine.StyleEngine;
import dev.tamboui.layout.Rect;
import dev.tamboui.style.MouseCursor;
import dev.tamboui.terminal.Frame;
import dev.tamboui.terminal.TestBackend;
import dev.tamboui.toolkit.app.ToolkitRunner;
import dev.tamboui.toolkit.elements.DialogElement;
import dev.tamboui.toolkit.elements.FormFieldElement;
import dev.tamboui.toolkit.elements.Panel;
import dev.tamboui.toolkit.elements.StackElement;
import dev.tamboui.toolkit.elements.TextAreaElement;
import dev.tamboui.toolkit.elements.TextElement;
import dev.tamboui.toolkit.elements.TextInputElement;
import dev.tamboui.tui.TuiConfig;
import dev.tamboui.tui.event.MouseEvent;
import dev.tamboui.widgets.form.BooleanFieldState;
import dev.tamboui.widgets.form.FieldType;
import dev.tamboui.widgets.form.SelectFieldState;
import dev.tamboui.widgets.input.TextAreaState;
import dev.tamboui.widgets.input.TextInputState;

import static dev.tamboui.toolkit.Toolkit.panel;
import static dev.tamboui.toolkit.Toolkit.row;
import static dev.tamboui.toolkit.Toolkit.text;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests for mouse cursor support in {@link StyledElement}, built-in element defaults,
 * CSS integration, z-order occlusion, and {@link ToolkitRunner}.
 */
class MouseCursorElementTest {

    private static final String OSC22_PREFIX = "\u001b]22;";
    private static final String OSC22_RESET = "\u001b]22;\u001b\\";

    @Test
    @DisplayName("resolution priority is explicit > CSS > element default")
    void resolutionPriorityExplicitOverCssOverDefault() {
        StyleEngine engine = StyleEngine.create();
        engine.addStylesheet("TextInputElement { cursor: pointer; }");
        DefaultRenderContext context = DefaultRenderContext.createEmpty();
        context.setStyleEngine(engine);

        Rect area = Rect.of(30, 3);

        // 1. Built-in default (no CSS engine)
        Frame defaultFrame = Frame.forTesting(Buffer.empty(area));
        new TextInputElement(new TextInputState()).render(defaultFrame, area, DefaultRenderContext.createEmpty());
        assertThat(defaultFrame.mouseCursorAt(5, 1)).contains(MouseCursor.TEXT);

        // 2. CSS overrides built-in default
        Frame cssFrame = Frame.forTesting(Buffer.empty(area));
        new TextInputElement(new TextInputState()).render(cssFrame, area, context);
        assertThat(cssFrame.mouseCursorAt(5, 1)).contains(MouseCursor.POINTER);

        // 3. Explicit programmatic cursor overrides CSS
        Frame explicitFrame = Frame.forTesting(Buffer.empty(area));
        new TextInputElement(new TextInputState())
                .mouseCursor(MouseCursor.NOT_ALLOWED)
                .render(explicitFrame, area, context);
        assertThat(explicitFrame.mouseCursorAt(5, 1)).contains(MouseCursor.NOT_ALLOWED);
    }

    @Test
    @DisplayName("parent cursor falls through to unset children, while explicit child cursor overrides")
    void parentFallthroughAndChildOverride() {
        Rect area = Rect.of(30, 6);
        Frame frame = Frame.forTesting(Buffer.empty(area));
        DefaultRenderContext context = DefaultRenderContext.createEmpty();

        Panel root = panel(
                new TextElement("Inherited via geometry").length(2),
                new TextElement("Explicit default").mouseCursor(MouseCursor.DEFAULT).length(2)
        ).mouseCursor(MouseCursor.POINTER);

        root.render(frame, area, context);

        // First child (inside border at y=1..2): unset -> inherits parent's POINTER
        assertThat(frame.mouseCursorAt(5, 1)).contains(MouseCursor.POINTER);
        // Second child (inside border at y=3..4): explicit DEFAULT overrides parent
        assertThat(frame.mouseCursorAt(5, 3)).contains(MouseCursor.DEFAULT);
    }

    @Test
    @DisplayName("built-in elements register expected default mouse cursors")
    void builtInElementDefaults() {
        Rect area = Rect.of(30, 5);
        DefaultRenderContext context = DefaultRenderContext.createEmpty();

        Frame inputFrame = Frame.forTesting(Buffer.empty(area));
        new TextInputElement(new TextInputState()).render(inputFrame, area, context);
        assertThat(inputFrame.mouseCursorAt(5, 1)).contains(MouseCursor.TEXT);

        Frame textAreaFrame = Frame.forTesting(Buffer.empty(area));
        new TextAreaElement(new TextAreaState()).render(textAreaFrame, area, context);
        assertThat(textAreaFrame.mouseCursorAt(5, 1)).contains(MouseCursor.TEXT);

        Frame textFieldFrame = Frame.forTesting(Buffer.empty(area));
        new FormFieldElement("Name", new TextInputState()).render(textFieldFrame, area, context);
        assertThat(textFieldFrame.mouseCursorAt(5, 0)).contains(MouseCursor.TEXT);

        Frame checkboxFieldFrame = Frame.forTesting(Buffer.empty(area));
        new FormFieldElement("Agree", new BooleanFieldState(false), FieldType.CHECKBOX)
                .render(checkboxFieldFrame, area, context);
        assertThat(checkboxFieldFrame.mouseCursorAt(5, 0)).contains(MouseCursor.POINTER);

        Frame selectFieldFrame = Frame.forTesting(Buffer.empty(area));
        new FormFieldElement("Role", new SelectFieldState(Arrays.asList("Admin", "User"), 0))
                .render(selectFieldFrame, area, context);
        assertThat(selectFieldFrame.mouseCursorAt(5, 0)).contains(MouseCursor.POINTER);
    }

    @Test
    @DisplayName("DialogElement in StackElement occludes background cursor only within dialog bounds")
    void dialogOccludesBackgroundCursorOnlyWithinDialogBounds() {
        Rect area = Rect.of(60, 20);
        Frame frame = Frame.forTesting(Buffer.empty(area));
        DefaultRenderContext context = DefaultRenderContext.createEmpty();

        TextAreaElement backgroundEditor = new TextAreaElement(new TextAreaState());
        DialogElement dialog = new DialogElement("Confirm",
                new TextElement("Are you sure?"),
                new TextInputElement(new TextInputState()).length(1))
                .width(24)
                .length(6);

        StackElement stack = new StackElement(backgroundEditor, dialog);
        stack.render(frame, area, context);

        // Background outside the centered 24x6 dialog (centered at x=18..41, y=7..12) stays TEXT
        assertThat(frame.mouseCursorAt(2, 2)).contains(MouseCursor.TEXT);
        assertThat(frame.mouseCursorAt(55, 18)).contains(MouseCursor.TEXT);

        // Dialog border/body occludes background TEXT with DEFAULT
        assertThat(frame.mouseCursorAt(18, 7)).contains(MouseCursor.DEFAULT);
        assertThat(frame.mouseCursorAt(22, 8)).contains(MouseCursor.DEFAULT);

        // TextInputElement inside the dialog overrides dialog's DEFAULT back to TEXT
        assertThat(frame.mouseCursorAt(22, 9)).contains(MouseCursor.TEXT);
    }

    @Test
    @DisplayName("ToolkitRunner end-to-end emits OSC 22 on hover across styled elements")
    void toolkitRunnerEndToEndHoverEmitsOsc22() throws Exception {
        TestBackend backend = new TestBackend(40, 10);
        TuiConfig config = TuiConfig.builder()
                .rawMode(false)
                .alternateScreen(false)
                .hideCursor(false)
                .mouseCapture(true)
                .mouseMotion(true)
                .noTick()
                .shutdownHook(false)
                .pollTimeout(Duration.ofMillis(10))
                .backend(backend)
                .build();

        try (ToolkitRunner runner = ToolkitRunner.builder().config(config).build()) {
            Thread t = new Thread(() -> {
                try {
                    runner.run(() -> row(
                            panel(text("Left")).mouseCursor(MouseCursor.POINTER).length(20),
                            panel(text("Right")).mouseCursor(MouseCursor.CROSSHAIR).length(20)
                    ));
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }, "test-toolkit-runner");
            t.start();

            awaitBarrier(runner);
            runner.tuiRunner().dispatch(MouseEvent.move(5, 5));
            awaitBarrier(runner);
            runner.tuiRunner().dispatch(MouseEvent.move(25, 5));
            awaitBarrier(runner);

            runner.quit();
            t.join(2000);
        }

        assertThat(extractOsc22Sequences(backend.rawOutput()))
                .isEqualTo("\u001b]22;pointer\u001b\\\u001b]22;crosshair\u001b\\" + OSC22_RESET);
    }

    private static void awaitBarrier(ToolkitRunner runner) throws InterruptedException {
        CountDownLatch latch = new CountDownLatch(1);
        runner.tuiRunner().runLater(latch::countDown);
        assertThat(latch.await(2, TimeUnit.SECONDS)).isTrue();
    }

    private static String extractOsc22Sequences(String rawOutput) {
        StringBuilder sb = new StringBuilder();
        int idx = 0;
        while ((idx = rawOutput.indexOf(OSC22_PREFIX, idx)) >= 0) {
            int end = rawOutput.indexOf("\u001b\\", idx + OSC22_PREFIX.length());
            if (end < 0) {
                break;
            }
            sb.append(rawOutput, idx, end + 2);
            idx = end + 2;
        }
        return sb.toString();
    }
}
