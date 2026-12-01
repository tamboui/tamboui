/*
 * Copyright TamboUI Contributors
 * SPDX-License-Identifier: MIT
 */
package dev.tamboui.tui.bindings;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import dev.tamboui.tui.event.KeyCode;
import dev.tamboui.tui.event.KeyEvent;
import dev.tamboui.tui.event.KeyEventKind;
import dev.tamboui.tui.event.KeyModifiers;
import dev.tamboui.tui.event.MouseButton;
import dev.tamboui.tui.event.MouseEvent;
import dev.tamboui.tui.event.MouseEventKind;

import static org.assertj.core.api.Assertions.*;

class BindingsTest {

    @Test
    @DisplayName("Standard bindings match arrow keys for navigation")
    void standardBindingsMatchArrowKeys() {
        Bindings bindings = BindingSets.standard();

        KeyEvent up = KeyEvent.ofKey(KeyCode.UP, bindings);
        KeyEvent down = KeyEvent.ofKey(KeyCode.DOWN, bindings);
        KeyEvent left = KeyEvent.ofKey(KeyCode.LEFT, bindings);
        KeyEvent right = KeyEvent.ofKey(KeyCode.RIGHT, bindings);

        assertThat(up.isUp()).isTrue();
        assertThat(down.isDown()).isTrue();
        assertThat(left.isLeft()).isTrue();
        assertThat(right.isRight()).isTrue();
    }

    @Test
    @DisplayName("Vim bindings match hjkl for navigation")
    void vimBindingsMatchHjkl() {
        Bindings bindings = BindingSets.vim();

        KeyEvent h = KeyEvent.ofChar('h', bindings);
        KeyEvent j = KeyEvent.ofChar('j', bindings);
        KeyEvent k = KeyEvent.ofChar('k', bindings);
        KeyEvent l = KeyEvent.ofChar('l', bindings);

        assertThat(h.isLeft()).isTrue();
        assertThat(j.isDown()).isTrue();
        assertThat(k.isUp()).isTrue();
        assertThat(l.isRight()).isTrue();
    }

    @Test
    @DisplayName("Vim bindings also match arrow keys")
    void vimBindingsMatchArrowKeys() {
        Bindings bindings = BindingSets.vim();

        KeyEvent up = KeyEvent.ofKey(KeyCode.UP, bindings);
        KeyEvent down = KeyEvent.ofKey(KeyCode.DOWN, bindings);

        assertThat(up.isUp()).isTrue();
        assertThat(down.isDown()).isTrue();
    }

    @Test
    @DisplayName("Standard bindings do not match vim keys for navigation")
    void standardBindingsDoNotMatchVimKeys() {
        Bindings bindings = BindingSets.standard();

        KeyEvent h = KeyEvent.ofChar('h', bindings);
        KeyEvent j = KeyEvent.ofChar('j', bindings);

        assertThat(h.isLeft()).isFalse();
        assertThat(j.isDown()).isFalse();
    }

    @Test
    @DisplayName("Enter key triggers confirm action")
    void enterKeyTriggersConfirm() {
        Bindings bindings = BindingSets.standard();
        KeyEvent enter = KeyEvent.ofKey(KeyCode.ENTER, bindings);

        assertThat(enter.isConfirm()).isTrue();
    }

    @Test
    @DisplayName("Escape key triggers cancel action")
    void escapeKeyTriggersCancel() {
        Bindings bindings = BindingSets.standard();
        KeyEvent escape = KeyEvent.ofKey(KeyCode.ESCAPE, bindings);

        assertThat(escape.isCancel()).isTrue();
    }

    @Test
    @DisplayName("Tab key triggers focus next action")
    void tabKeyTriggersFocusNext() {
        Bindings bindings = BindingSets.standard();
        KeyEvent tab = KeyEvent.ofKey(KeyCode.TAB, bindings);

        assertThat(tab.isFocusNext()).isTrue();
    }

    @Test
    @DisplayName("Shift+Tab triggers focus previous action")
    void shiftTabTriggersFocusPrevious() {
        Bindings bindings = BindingSets.standard();
        KeyEvent shiftTab = KeyEvent.ofKey(KeyCode.TAB, KeyModifiers.SHIFT, bindings);

        assertThat(shiftTab.isFocusPrevious()).isTrue();
    }

    @Test
    @DisplayName("q or Ctrl+C triggers quit action")
    void qOrCtrlCTriggersQuit() {
        Bindings bindings = BindingSets.standard();

        KeyEvent q = KeyEvent.ofChar('q', bindings);
        KeyEvent ctrlC = KeyEvent.ofChar('c', KeyModifiers.CTRL, bindings);

        assertThat(q.isQuit()).isTrue();
        assertThat(ctrlC.isQuit()).isTrue();
    }

    @Test
    @DisplayName("Page up and page down work")
    void pageUpAndPageDownWork() {
        Bindings bindings = BindingSets.standard();

        KeyEvent pageUp = KeyEvent.ofKey(KeyCode.PAGE_UP, bindings);
        KeyEvent pageDown = KeyEvent.ofKey(KeyCode.PAGE_DOWN, bindings);

        assertThat(pageUp.isPageUp()).isTrue();
        assertThat(pageDown.isPageDown()).isTrue();
    }

    @Test
    @DisplayName("Home and End work")
    void homeAndEndWork() {
        Bindings bindings = BindingSets.standard();

        KeyEvent home = KeyEvent.ofKey(KeyCode.HOME, bindings);
        KeyEvent end = KeyEvent.ofKey(KeyCode.END, bindings);

        assertThat(home.isHome()).isTrue();
        assertThat(end.isEnd()).isTrue();
    }

    @Test
    @DisplayName("Vim bindings have g and G for home/end")
    void vimBindingsHaveGForHomeEnd() {
        Bindings bindings = BindingSets.vim();

        KeyEvent g = KeyEvent.ofChar('g', bindings);
        KeyEvent G = KeyEvent.ofChar('G', bindings);

        assertThat(g.isHome()).isTrue();
        assertThat(G.isEnd()).isTrue();
    }

    @Test
    @DisplayName("matches method returns true for matching action")
    void matchesMethodWorks() {
        Bindings bindings = BindingSets.standard();
        KeyEvent up = KeyEvent.ofKey(KeyCode.UP, bindings);

        assertThat(up.matches(Actions.MOVE_UP)).isTrue();
        assertThat(up.matches(Actions.MOVE_DOWN)).isFalse();
    }

    @Test
    @DisplayName("action method returns the action for a key event")
    void actionMethodWorks() {
        Bindings bindings = BindingSets.standard();
        KeyEvent up = KeyEvent.ofKey(KeyCode.UP, bindings);

        assertThat(up.action()).contains(Actions.MOVE_UP);
    }

    @Test
    @DisplayName("action method returns empty for unbound key")
    void actionMethodReturnsEmptyForUnboundKey() {
        Bindings bindings = BindingSets.standard();
        KeyEvent x = KeyEvent.ofChar('x', bindings);

        assertThat(x.action()).isEmpty();
    }

    @Test
    @DisplayName("Custom bindings can be built")
    void customBindingsCanBeBuilt() {
        Bindings custom = BindingSets.standard()
            .toBuilder()
            .bind(KeyTrigger.ch('x'), Actions.QUIT)
            .build();

        KeyEvent x = KeyEvent.ofChar('x', custom);
        assertThat(x.isQuit()).isTrue();
    }

    @Test
    @DisplayName("Emacs bindings have Ctrl+N/P for navigation")
    void emacsBindingsHaveCtrlNP() {
        Bindings bindings = BindingSets.emacs();

        KeyEvent ctrlN = KeyEvent.ofChar('n', KeyModifiers.CTRL, bindings);
        KeyEvent ctrlP = KeyEvent.ofChar('p', KeyModifiers.CTRL, bindings);

        assertThat(ctrlN.isDown()).isTrue();
        assertThat(ctrlP.isUp()).isTrue();
    }

    @Test
    @DisplayName("Select action with space and enter")
    void selectActionWithSpaceAndEnter() {
        Bindings bindings = BindingSets.standard();

        KeyEvent space = KeyEvent.ofChar(' ', bindings);
        KeyEvent enter = KeyEvent.ofKey(KeyCode.ENTER, bindings);

        assertThat(space.isSelect()).isTrue();
        assertThat(enter.isSelect()).isTrue();
    }

    // ========== Mouse Event Tests ==========

    @Test
    @DisplayName("Left mouse press matches click action")
    void leftMousePressMatchesClickAction() {
        Bindings bindings = BindingSets.standard();
        MouseEvent click = MouseEvent.press(MouseButton.LEFT, 10, 20, bindings);

        assertThat(click.isClick()).isTrue();
        assertThat(click.matches(Actions.CLICK)).isTrue();
    }

    @Test
    @DisplayName("Right mouse press matches right click action")
    void rightMousePressMatchesRightClickAction() {
        Bindings bindings = BindingSets.standard();
        MouseEvent rightClick = MouseEvent.press(MouseButton.RIGHT, 10, 20, bindings);

        assertThat(rightClick.isRightClick()).isTrue();
        assertThat(rightClick.matches(Actions.RIGHT_CLICK)).isTrue();
    }

    @Test
    @DisplayName("Custom bindings can include mouse triggers")
    void customBindingsCanIncludeMouseTriggers() {
        Bindings custom = BindingSets.standard()
            .toBuilder()
            .bind(MouseTrigger.click(), "customAction")
            .build();

        MouseEvent click = MouseEvent.press(MouseButton.LEFT, 0, 0, custom);
        assertThat(click.matches("customAction")).isTrue();
    }

    @Test
    @DisplayName("Mouse event action method works")
    void mouseEventActionMethodWorks() {
        Bindings bindings = BindingSets.standard();
        MouseEvent click = MouseEvent.press(MouseButton.LEFT, 5, 5, bindings);

        assertThat(click.action()).contains(Actions.CLICK);
    }

    // ========== MouseTrigger Tests ==========

    @Test
    @DisplayName("Ctrl+click matches Ctrl+left press")
    void ctrlClickMatchesCtrlLeftPress() {
        MouseTrigger trigger = MouseTrigger.ctrlClick();
        MouseEvent ctrlClick = new MouseEvent(
            MouseEventKind.PRESS, MouseButton.LEFT, 10, 20, KeyModifiers.CTRL);

        assertThat(trigger.matches(ctrlClick)).isTrue();
    }

    @Test
    @DisplayName("Ctrl+click does not match plain click")
    void ctrlClickDoesNotMatchPlainClick() {
        MouseTrigger trigger = MouseTrigger.ctrlClick();
        MouseEvent plainClick = new MouseEvent(
            MouseEventKind.PRESS, MouseButton.LEFT, 10, 20, KeyModifiers.NONE);

        assertThat(trigger.matches(plainClick)).isFalse();
    }

    @Test
    @DisplayName("Shift+click matches Shift+left press")
    void shiftClickMatchesShiftLeftPress() {
        MouseTrigger trigger = MouseTrigger.shiftClick();
        MouseEvent shiftClick = new MouseEvent(
            MouseEventKind.PRESS, MouseButton.LEFT, 10, 20, KeyModifiers.SHIFT);

        assertThat(trigger.matches(shiftClick)).isTrue();
    }

    @Test
    @DisplayName("Alt+click matches Alt+left press")
    void altClickMatchesAltLeftPress() {
        MouseTrigger trigger = MouseTrigger.altClick();
        MouseEvent altClick = new MouseEvent(
            MouseEventKind.PRESS, MouseButton.LEFT, 10, 20, KeyModifiers.ALT);

        assertThat(trigger.matches(altClick)).isTrue();
    }

    @Test
    @DisplayName("Middle click matches middle button press")
    void middleClickMatchesMiddlePress() {
        MouseTrigger trigger = MouseTrigger.middleClick();
        MouseEvent middleClick = new MouseEvent(
            MouseEventKind.PRESS, MouseButton.MIDDLE, 10, 20, KeyModifiers.NONE);

        assertThat(trigger.matches(middleClick)).isTrue();
    }

    @Test
    @DisplayName("Release trigger matches release events")
    void releaseTriggerMatchesReleaseEvents() {
        MouseTrigger trigger = MouseTrigger.release(MouseButton.LEFT);
        MouseEvent release = new MouseEvent(
            MouseEventKind.RELEASE, MouseButton.LEFT, 10, 20, KeyModifiers.NONE);

        assertThat(trigger.matches(release)).isTrue();
    }

    @Test
    @DisplayName("Release trigger does not match press events")
    void releaseTriggerDoesNotMatchPressEvents() {
        MouseTrigger trigger = MouseTrigger.release(MouseButton.LEFT);
        MouseEvent press = new MouseEvent(
            MouseEventKind.PRESS, MouseButton.LEFT, 10, 20, KeyModifiers.NONE);

        assertThat(trigger.matches(press)).isFalse();
    }

    @Test
    @DisplayName("Scroll up trigger matches scroll up event")
    void scrollUpTriggerMatchesScrollUpEvent() {
        MouseTrigger trigger = MouseTrigger.scrollUp();
        MouseEvent scrollUp = new MouseEvent(
            MouseEventKind.SCROLL_UP, MouseButton.NONE, 10, 20, KeyModifiers.NONE);

        assertThat(trigger.matches(scrollUp)).isTrue();
    }

    @Test
    @DisplayName("Scroll down trigger matches scroll down event")
    void scrollDownTriggerMatchesScrollDownEvent() {
        MouseTrigger trigger = MouseTrigger.scrollDown();
        MouseEvent scrollDown = new MouseEvent(
            MouseEventKind.SCROLL_DOWN, MouseButton.NONE, 10, 20, KeyModifiers.NONE);

        assertThat(trigger.matches(scrollDown)).isTrue();
    }

    @Test
    @DisplayName("Scroll left trigger matches scroll left event")
    void scrollLeftTriggerMatchesScrollLeftEvent() {
        MouseTrigger trigger = MouseTrigger.scrollLeft();
        MouseEvent scrollLeft = new MouseEvent(
            MouseEventKind.SCROLL_LEFT, MouseButton.NONE, 10, 20, KeyModifiers.NONE);

        assertThat(trigger.matches(scrollLeft)).isTrue();
    }

    @Test
    @DisplayName("Scroll right trigger matches scroll right event")
    void scrollRightTriggerMatchesScrollRightEvent() {
        MouseTrigger trigger = MouseTrigger.scrollRight();
        MouseEvent scrollRight = new MouseEvent(
            MouseEventKind.SCROLL_RIGHT, MouseButton.NONE, 10, 20, KeyModifiers.NONE);

        assertThat(trigger.matches(scrollRight)).isTrue();
    }

    @Test
    @DisplayName("Scroll left and right actions match in standard bindings")
    void scrollLeftAndRightActionsMatchInStandardBindings() {
        Bindings bindings = BindingSets.standard();

        MouseEvent scrollLeft = new MouseEvent(
            MouseEventKind.SCROLL_LEFT, MouseButton.NONE, 0, 0, KeyModifiers.NONE, bindings);
        MouseEvent scrollRight = new MouseEvent(
            MouseEventKind.SCROLL_RIGHT, MouseButton.NONE, 0, 0, KeyModifiers.NONE, bindings);

        assertThat(scrollLeft.matches(Actions.SCROLL_LEFT)).isTrue();
        assertThat(scrollRight.matches(Actions.SCROLL_RIGHT)).isTrue();
    }

    @Test
    @DisplayName("Horizontal scroll events match the generic scroll action")
    void horizontalScrollMatchesGenericScrollAction() {
        Bindings bindings = BindingSets.standard();

        MouseEvent scrollLeft = new MouseEvent(
            MouseEventKind.SCROLL_LEFT, MouseButton.NONE, 0, 0, KeyModifiers.NONE, bindings);
        MouseEvent scrollRight = new MouseEvent(
            MouseEventKind.SCROLL_RIGHT, MouseButton.NONE, 0, 0, KeyModifiers.NONE, bindings);

        assertThat(scrollLeft.matches(Actions.SCROLL)).isTrue();
        assertThat(scrollRight.matches(Actions.SCROLL)).isTrue();
    }

    @Test
    @DisplayName("Drag trigger matches drag events")
    void dragTriggerMatchesDragEvents() {
        MouseTrigger trigger = MouseTrigger.drag(MouseButton.LEFT);
        MouseEvent drag = new MouseEvent(
            MouseEventKind.DRAG, MouseButton.LEFT, 10, 20, KeyModifiers.NONE);

        assertThat(trigger.matches(drag)).isTrue();
    }

    @Test
    @DisplayName("MouseTrigger.of creates custom trigger")
    void mouseTriggerOfCreatesCustomTrigger() {
        MouseTrigger trigger = MouseTrigger.of(
            MouseEventKind.PRESS, MouseButton.RIGHT, true, true, false);
        MouseEvent event = new MouseEvent(
            MouseEventKind.PRESS, MouseButton.RIGHT, 0, 0,
            KeyModifiers.of(true, true, false));

        assertThat(trigger.matches(event)).isTrue();
    }

    @Test
    @DisplayName("MouseTrigger describe returns readable description")
    void mouseTriggerDescribeReturnsReadableDescription() {
        assertThat(MouseTrigger.click().describe()).isEqualTo("Mouse.LEFT.PRESS");
        assertThat(MouseTrigger.ctrlClick().describe()).isEqualTo("Ctrl+Mouse.LEFT.PRESS");
        assertThat(MouseTrigger.scrollUp().describe()).isEqualTo("Mouse.SCROLL_UP");
    }

    // ========== KeyTrigger Tests ==========

    @Test
    @DisplayName("chIgnoreCase matches both uppercase and lowercase")
    void chIgnoreCaseMatchesBothCases() {
        KeyTrigger trigger = KeyTrigger.chIgnoreCase('k');

        KeyEvent lowercase = KeyEvent.ofChar('k');
        KeyEvent uppercase = KeyEvent.ofChar('K');

        assertThat(trigger.matches(lowercase)).isTrue();
        assertThat(trigger.matches(uppercase)).isTrue();
    }

    @Test
    @DisplayName("ch (case-sensitive) only matches exact case")
    void chCaseSensitiveOnlyMatchesExactCase() {
        KeyTrigger trigger = KeyTrigger.ch('k');

        KeyEvent lowercase = KeyEvent.ofChar('k');
        KeyEvent uppercase = KeyEvent.ofChar('K');

        assertThat(trigger.matches(lowercase)).isTrue();
        assertThat(trigger.matches(uppercase)).isFalse();
    }

    @Test
    @DisplayName("ctrl() creates Ctrl+char trigger")
    void ctrlCreatesCtrlCharTrigger() {
        KeyTrigger trigger = KeyTrigger.ctrl('u');
        KeyEvent ctrlU = KeyEvent.ofChar('u', KeyModifiers.CTRL);

        assertThat(trigger.matches(ctrlU)).isTrue();
    }

    @Test
    @DisplayName("ctrl() does not match without Ctrl modifier")
    void ctrlDoesNotMatchWithoutModifier() {
        KeyTrigger trigger = KeyTrigger.ctrl('u');
        KeyEvent plainU = KeyEvent.ofChar('u');

        assertThat(trigger.matches(plainU)).isFalse();
    }

    @Test
    @DisplayName("alt() creates Alt+char trigger")
    void altCreatesAltCharTrigger() {
        KeyTrigger trigger = KeyTrigger.alt('v');
        KeyEvent altV = KeyEvent.ofChar('v', KeyModifiers.ALT);

        assertThat(trigger.matches(altV)).isTrue();
    }

    @Test
    @DisplayName("key with modifiers matches correctly")
    void keyWithModifiersMatchesCorrectly() {
        KeyTrigger trigger = KeyTrigger.key(KeyCode.TAB, false, false, true);
        KeyEvent shiftTab = KeyEvent.ofKey(KeyCode.TAB, KeyModifiers.SHIFT);

        assertThat(trigger.matches(shiftTab)).isTrue();
    }

    @Test
    @DisplayName("KeyTrigger describe returns readable description")
    void keyTriggerDescribeReturnsReadableDescription() {
        assertThat(KeyTrigger.key(KeyCode.UP).describe()).isEqualTo("Up");
        assertThat(KeyTrigger.ctrl('c').describe()).isEqualTo("Ctrl+c");
        assertThat(KeyTrigger.alt('v').describe()).isEqualTo("Alt+v");
        assertThat(KeyTrigger.ch(' ').describe()).isEqualTo("Space");
        assertThat(KeyTrigger.key(KeyCode.TAB, false, false, true).describe())
            .isEqualTo("Shift+Tab");
        assertThat(KeyTrigger.key(KeyCode.ENTER).withSuper().describe()).isEqualTo("Super+Enter");
    }

    @Test
    @DisplayName("KeyTrigger ignores RELEASE events by default")
    void keyTriggerIgnoresReleaseByDefault() {
        KeyTrigger trigger = KeyTrigger.ch('q');

        KeyEvent press = KeyEvent.builder().code(KeyCode.CHAR).character('q').kind(KeyEventKind.PRESS).build();
        KeyEvent repeat = KeyEvent.builder().code(KeyCode.CHAR).character('q').kind(KeyEventKind.REPEAT).build();
        KeyEvent release = KeyEvent.builder().code(KeyCode.CHAR).character('q').kind(KeyEventKind.RELEASE).build();

        assertThat(trigger.matches(press)).isTrue();
        assertThat(trigger.matches(repeat)).isTrue();
        assertThat(trigger.matches(release)).isFalse();
    }

    @Test
    @DisplayName("KeyTrigger with explicit RELEASE kind matches only release events")
    void keyTriggerWithExplicitReleaseKind() {
        KeyTrigger trigger = KeyTrigger.ch('q').withKind(dev.tamboui.tui.event.KeyEventKind.RELEASE);

        KeyEvent press = KeyEvent.builder().code(KeyCode.CHAR).character('q').kind(KeyEventKind.PRESS).build();
        KeyEvent release = KeyEvent.builder().code(KeyCode.CHAR).character('q').kind(KeyEventKind.RELEASE).build();

        assertThat(trigger.matches(press)).isFalse();
        assertThat(trigger.matches(release)).isTrue();
    }

    @Test
    @DisplayName("KeyTrigger matches base layout key code point for chords (Ctrl+с on Russian layout -> Ctrl+c)")
    void keyTriggerMatchesBaseLayoutKeyForChord() {
        KeyTrigger trigger = KeyTrigger.ctrl('c');

        // Ctrl + Cyrillic 'с' (code point 1089) with base layout 'c' (code point 99)
        KeyEvent ctrlCyrillicS = KeyEvent.builder()
                .code(KeyCode.CHAR)
                .character('с')
                .modifiers(KeyModifiers.CTRL)
                .keyCodePoint(1089)
                .baseLayoutKeyCodePoint(99)
                .build();

        assertThat(trigger.matches(ctrlCyrillicS)).isTrue();
    }

    @Test
    @DisplayName("Standard bindings match keypad navigation keys (KP_Up -> moveUp, KP_Enter -> confirm)")
    void standardBindingsMatchKeypadNavigation() {
        KeyEvent kpUp = KeyEvent.builder().code(KeyCode.KP_UP).build();
        assertThat(kpUp.isUp()).as("KP_Up triggers moveUp").isTrue();

        KeyEvent kpEnter = KeyEvent.builder().code(KeyCode.KP_ENTER).build();
        assertThat(kpEnter.isConfirm()).as("KP_Enter triggers confirm").isTrue();
        assertThat(kpEnter.isSelect()).as("KP_Enter triggers select").isTrue();

        KeyEvent kpHome = KeyEvent.builder().code(KeyCode.KP_HOME).build();
        assertThat(kpHome.isHome()).as("KP_Home triggers home").isTrue();

        KeyEvent kpDelete = KeyEvent.builder().code(KeyCode.KP_DELETE).build();
        assertThat(kpDelete.isDeleteForward()).as("KP_Delete triggers deleteForward").isTrue();
    }

    @Test
    @DisplayName("KeyTrigger.key targets a keypad KeyCode distinctly from its main-row equivalent")
    void keyTriggerTargetsKeypadDistinctly() {
        KeyTrigger kpOneTrigger = KeyTrigger.key(KeyCode.KP_1);
        KeyEvent kp1 = KeyEvent.builder().code(KeyCode.KP_1).character('1').build();
        KeyEvent main1 = KeyEvent.builder().code(KeyCode.CHAR).character('1').build();

        assertThat(kpOneTrigger.matches(kp1)).as("KP_1 trigger matches KP_1 event").isTrue();
        assertThat(kpOneTrigger.matches(main1)).as("KP_1 trigger does not match main '1'").isFalse();
    }

    @Test
    @DisplayName("KeyTrigger does not match base layout key for plain typing (typing 'й' on Russian layout is not ch('q'))")
    void keyTriggerDoesNotMatchBaseLayoutKeyForPlainTyping() {
        KeyTrigger trigger = KeyTrigger.ch('q');

        // Plain Cyrillic 'й' (code point 1081) with base layout 'q' (code point 113) and no modifier
        KeyEvent cyrillicI = KeyEvent.builder()
                .code(KeyCode.CHAR)
                .character('й')
                .keyCodePoint(1081)
                .baseLayoutKeyCodePoint(113)
                .build();

        assertThat(trigger.matches(cyrillicI)).isFalse();
        assertThat(cyrillicI.isQuit()).isFalse();
    }

    @Test
    @DisplayName("KeyTrigger matches shifted key code point")
    void keyTriggerMatchesShiftedKey() {
        KeyTrigger trigger = KeyTrigger.ch('+');

        KeyEvent shiftedEquals = KeyEvent.builder()
                .code(KeyCode.CHAR)
                .modifiers(KeyModifiers.SHIFT)
                .keyCodePoint('=')
                .shiftedKeyCodePoint('+')
                .text("+")
                .build();

        assertThat(trigger.matches(shiftedEquals)).isTrue();
    }

    @Test
    @DisplayName("KeyTrigger with Super modifier matches event with Super")
    void keyTriggerSuperModifier() {
        KeyTrigger trigger = KeyTrigger.key(KeyCode.ENTER).withSuper();

        KeyEvent eventWithSuper = KeyEvent.builder()
                .code(KeyCode.ENTER)
                .modifiers(KeyModifiers.SUPER)
                .build();
        KeyEvent eventWithoutSuper = KeyEvent.builder()
                .code(KeyCode.ENTER)
                .modifiers(KeyModifiers.NONE)
                .build();

        assertThat(trigger.matches(eventWithSuper)).isTrue();
        assertThat(trigger.matches(eventWithoutSuper)).isFalse();
    }

    // ========== Bindings Interface Tests ==========

    @Test
    @DisplayName("triggersFor returns all triggers for an action")
    void triggersForReturnsAllTriggersForAction() {
        Bindings bindings = BindingSets.standard();
        List<InputTrigger> triggers = bindings.triggersFor(Actions.QUIT);

        assertThat(triggers).isNotEmpty();
        assertThat(triggers.size()).isGreaterThanOrEqualTo(2); // 'q' and Ctrl+C
    }

    @Test
    @DisplayName("triggersFor returns empty list for unknown action")
    void triggersForReturnsEmptyListForUnknownAction() {
        Bindings bindings = BindingSets.standard();
        List<InputTrigger> triggers = bindings.triggersFor("unknownAction");

        assertThat(triggers).isEmpty();
    }

    @Test
    @DisplayName("describeBindings returns formatted description")
    void describeBindingsReturnsFormattedDescription() {
        Bindings bindings = BindingSets.standard();
        String description = bindings.describeBindings(Actions.MOVE_UP);

        assertThat(description).isNotEmpty();
        assertThat(description).contains("Up");
    }

    // ========== BindingSets Tests ==========

    @Test
    @DisplayName("IntelliJ bindings work")
    void intellijBindingsWork() {
        Bindings bindings = BindingSets.intellij();

        KeyEvent up = KeyEvent.ofKey(KeyCode.UP, bindings);
        KeyEvent down = KeyEvent.ofKey(KeyCode.DOWN, bindings);

        assertThat(up.isUp()).isTrue();
        assertThat(down.isDown()).isTrue();
    }

    @Test
    @DisplayName("VSCode bindings work")
    void vscodeBindingsWork() {
        Bindings bindings = BindingSets.vscode();

        KeyEvent up = KeyEvent.ofKey(KeyCode.UP, bindings);
        KeyEvent down = KeyEvent.ofKey(KeyCode.DOWN, bindings);

        assertThat(up.isUp()).isTrue();
        assertThat(down.isDown()).isTrue();
    }

    @Test
    @DisplayName("Emacs bindings quit on Ctrl+C but not on q")
    void emacsBindingsQuitOnCtrlCButNotOnQ() {
        assertQuitsOnlyOnCtrlC(BindingSets.emacs());
    }

    @Test
    @DisplayName("IntelliJ bindings quit on Ctrl+C but not on q")
    void intellijBindingsQuitOnCtrlCButNotOnQ() {
        assertQuitsOnlyOnCtrlC(BindingSets.intellij());
    }

    @Test
    @DisplayName("VSCode bindings quit on Ctrl+C but not on q")
    void vscodeBindingsQuitOnCtrlCButNotOnQ() {
        assertQuitsOnlyOnCtrlC(BindingSets.vscode());
    }

    @Test
    @DisplayName("Vim bindings keep the standard quit keys")
    void vimBindingsKeepStandardQuitKeys() {
        Bindings bindings = BindingSets.vim();

        assertThat(KeyEvent.ofChar('q', bindings).isQuit()).isTrue();
        assertThat(bindings.describeBindings(Actions.QUIT)).isEqualTo("q, Q, Ctrl+c");
    }

    @Test
    @DisplayName("Binding sets list each trigger of an action once")
    void bindingSetsListEachTriggerOnce() {
        assertEachTriggerOnce("standard", BindingSets.standard());
        assertEachTriggerOnce("vim", BindingSets.vim());
        assertEachTriggerOnce("emacs", BindingSets.emacs());
        assertEachTriggerOnce("intellij", BindingSets.intellij());
        assertEachTriggerOnce("vscode", BindingSets.vscode());
    }

    @Test
    @DisplayName("defaults() returns standard bindings")
    void defaultsReturnsStandardBindings() {
        Bindings bindings = BindingSets.defaults();

        KeyEvent up = KeyEvent.ofKey(KeyCode.UP, bindings);
        assertThat(up.isUp()).isTrue();
    }

    @Test
    @DisplayName("macOS replaces word-nav with Option keys, dropping Ctrl+Arrow but keeping Ctrl+w")
    void macReplacesWordNavWithOptionKeys() {
        String saved = System.getProperty("os.name");
        try {
            System.setProperty("os.name", "Mac OS X");
            Bindings mac = BindingSets.defaults();

            // Option is the macOS word-editing modifier.
            assertThat(KeyEvent.ofKey(KeyCode.LEFT, KeyModifiers.ALT, mac).isWordLeft()).isTrue();
            assertThat(KeyEvent.ofKey(KeyCode.RIGHT, KeyModifiers.ALT, mac).isWordRight()).isTrue();
            assertThat(KeyEvent.ofKey(KeyCode.BACKSPACE, KeyModifiers.ALT, mac).isDeleteWordBackward()).isTrue();
            assertThat(KeyEvent.ofKey(KeyCode.DELETE, KeyModifiers.ALT, mac).isDeleteWordForward()).isTrue();
            // Ctrl+Arrow is Mission Control on macOS, so it is no longer a word key.
            assertThat(KeyEvent.ofKey(KeyCode.LEFT, KeyModifiers.CTRL, mac).isWordLeft()).isFalse();
            assertThat(KeyEvent.ofKey(KeyCode.BACKSPACE, KeyModifiers.CTRL, mac).isDeleteWordBackward()).isFalse();
            // Ctrl+w is the universal readline control byte and is kept.
            assertThat(KeyEvent.ofChar('w', KeyModifiers.CTRL, mac).isDeleteWordBackward()).isTrue();
        } finally {
            restoreOsName(saved);
        }
    }

    @Test
    @DisplayName("named sets stay literal and cross-platform (Ctrl word-nav), even on macOS")
    void namedSetsStayLiteralOnMac() {
        String saved = System.getProperty("os.name");
        try {
            System.setProperty("os.name", "Mac OS X");
            // standard()/vim()/etc are the stable cross-platform definitions; only defaults() resolves.
            assertThat(KeyEvent.ofKey(KeyCode.LEFT, KeyModifiers.CTRL, BindingSets.standard()).isWordLeft()).isTrue();
            assertThat(KeyEvent.ofKey(KeyCode.LEFT, KeyModifiers.ALT, BindingSets.standard()).isWordLeft()).isFalse();
        } finally {
            restoreOsName(saved);
        }
    }

    @Test
    @DisplayName("off macOS word-nav stays on the Ctrl keys")
    void wordNavUsesCtrlOffMac() {
        String saved = System.getProperty("os.name");
        try {
            System.setProperty("os.name", "Linux");
            Bindings other = BindingSets.defaults();

            assertThat(KeyEvent.ofKey(KeyCode.LEFT, KeyModifiers.ALT, other).isWordLeft()).isFalse();
            assertThat(KeyEvent.ofKey(KeyCode.LEFT, KeyModifiers.CTRL, other).isWordLeft()).isTrue();
        } finally {
            restoreOsName(saved);
        }
    }

    private static void restoreOsName(String saved) {
        if (saved == null) {
            System.clearProperty("os.name");
        } else {
            System.setProperty("os.name", saved);
        }
    }

    @Test
    @DisplayName("MouseTrigger does not match KeyEvent")
    void mouseTriggerDoesNotMatchKeyEvent() {
        MouseTrigger trigger = MouseTrigger.click();
        KeyEvent keyEvent = KeyEvent.ofKey(KeyCode.ENTER);

        assertThat(trigger.matches(keyEvent)).isFalse();
    }

    @Test
    @DisplayName("KeyTrigger does not match MouseEvent")
    void keyTriggerDoesNotMatchMouseEvent() {
        KeyTrigger trigger = KeyTrigger.key(KeyCode.ENTER);
        MouseEvent mouseEvent = MouseEvent.press(MouseButton.LEFT, 0, 0);

        assertThat(trigger.matches(mouseEvent)).isFalse();
    }

    private static void assertQuitsOnlyOnCtrlC(Bindings bindings) {
        assertThat(bindings.describeBindings(Actions.QUIT)).isEqualTo("Ctrl+c");
        assertThat(KeyEvent.ofChar('q', bindings).isQuit()).as("q quits").isFalse();
        assertThat(KeyEvent.ofChar('Q', bindings).isQuit()).as("Q quits").isFalse();
        assertThat(KeyEvent.ofChar('c', KeyModifiers.CTRL, bindings).isQuit()).as("Ctrl+c quits").isTrue();
    }

    private static void assertEachTriggerOnce(String name, Bindings bindings) {
        for (String action : ((DefaultBindings) bindings).actions()) {
            assertThat(bindings.triggersFor(action))
                .as("%s %s", name, action)
                .doesNotHaveDuplicates();
        }
    }

    // ========== Precedence and Specificity Tests (Issue #484) ==========

    @Test
    @DisplayName("Enter returns actions in precedence order with confirm before select")
    void enterReturnsActionsInPrecedenceOrder() {
        Bindings bindings = BindingSets.standard();
        KeyEvent enter = KeyEvent.ofKey(KeyCode.ENTER, bindings);

        assertThat(enter.actions()).containsExactly(Actions.CONFIRM, Actions.SELECT);
        assertThat(enter.action()).contains(Actions.CONFIRM);
    }

    @Test
    @DisplayName("Space returns only select action")
    void spaceReturnsOnlySelectAction() {
        Bindings bindings = BindingSets.standard();
        KeyEvent space = KeyEvent.ofChar(' ', bindings);

        assertThat(space.actions()).containsExactly(Actions.SELECT);
        assertThat(space.action()).contains(Actions.SELECT);
    }

    @Test
    @DisplayName("Shift+Tab returns only focusPrevious and does not match plain Tab trigger")
    void shiftTabReturnsOnlyFocusPrevious() {
        Bindings bindings = BindingSets.standard();
        KeyEvent shiftTab = KeyEvent.ofKey(KeyCode.TAB, KeyModifiers.SHIFT, bindings);

        assertThat(shiftTab.actions()).containsExactly(Actions.FOCUS_PREVIOUS);
        assertThat(shiftTab.action()).contains(Actions.FOCUS_PREVIOUS);
        assertThat(shiftTab.matches(Actions.FOCUS_NEXT)).isFalse();
    }

    @Test
    @DisplayName("Plain Tab returns only focusNext and does not match focusPrevious trigger")
    void plainTabReturnsOnlyFocusNext() {
        Bindings bindings = BindingSets.standard();
        KeyEvent tab = KeyEvent.ofKey(KeyCode.TAB, bindings);

        assertThat(tab.actions()).containsExactly(Actions.FOCUS_NEXT);
        assertThat(tab.action()).contains(Actions.FOCUS_NEXT);
        assertThat(tab.matches(Actions.FOCUS_PREVIOUS)).isFalse();
    }

    @Test
    @DisplayName("actionsFor returns empty list for unbound event")
    void actionsForReturnsEmptyForUnboundEvent() {
        Bindings bindings = BindingSets.standard();
        KeyEvent f12 = KeyEvent.ofKey(KeyCode.F12, bindings);

        assertThat(f12.actions()).isEmpty();
        assertThat(f12.action()).isEmpty();
    }

    @Test
    @DisplayName("actionsFor prefers higher specificity for Shift+Arrow over permissive match")
    void actionsForPrefersHigherSpecificityForShiftArrow() {
        Bindings custom = BindingSets.standard().toBuilder()
                .bind(KeyTrigger.key(KeyCode.UP, false, false, true), "selectUp")
                .build();

        KeyEvent shiftUp = KeyEvent.ofKey(KeyCode.UP, KeyModifiers.SHIFT, custom);
        // selectUp (exact shift match) has higher specificity than moveUp (permissive shift match)
        assertThat(shiftUp.actions()).containsExactly("selectUp", Actions.MOVE_UP);
        assertThat(shiftUp.action()).contains("selectUp");

        KeyEvent plainUp = KeyEvent.ofKey(KeyCode.UP, custom);
        assertThat(plainUp.actions()).containsExactly(Actions.MOVE_UP);
        assertThat(plainUp.action()).contains(Actions.MOVE_UP);
    }

    @Test
    @DisplayName("actionsFor prefers custom later bindings over default bindings")
    void actionsForPrefersCustomLaterBindings() {
        Bindings custom = BindingSets.standard().toBuilder()
                .bind(KeyTrigger.key(KeyCode.ENTER), "submit")
                .build();

        KeyEvent enter = KeyEvent.ofKey(KeyCode.ENTER, custom);
        assertThat(enter.actions()).containsExactly("submit", Actions.CONFIRM, Actions.SELECT);
        assertThat(enter.action()).contains("submit");
    }

    @Test
    @DisplayName("actionsFor prefers rebound bindings")
    void actionsForPrefersReboundBindings() {
        Bindings custom = BindingSets.standard().toBuilder()
                .rebind(KeyTrigger.key(KeyCode.ENTER), Actions.SELECT)
                .build();

        KeyEvent enter = KeyEvent.ofKey(KeyCode.ENTER, custom);
        assertThat(enter.actions()).containsExactly(Actions.SELECT, Actions.CONFIRM);
        assertThat(enter.action()).contains(Actions.SELECT);
    }

    @Test
    @DisplayName("actionsFor returns mouse scroll actions in precedence order")
    void actionsForReturnsMouseScrollActionsInPrecedenceOrder() {
        Bindings bindings = BindingSets.standard();
        MouseEvent scrollUp = new MouseEvent(
                MouseEventKind.SCROLL_UP, MouseButton.NONE, 0, 0, KeyModifiers.NONE, bindings);

        assertThat(scrollUp.actions()).containsExactly(Actions.SCROLL_UP, Actions.SCROLL);
        assertThat(scrollUp.action()).contains(Actions.SCROLL_UP);
    }
}
