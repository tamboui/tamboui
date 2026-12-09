package dev.tamboui.css;

import java.util.Collections;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import dev.tamboui.css.cascade.CssStyleResolver;
import dev.tamboui.css.cascade.PseudoClassState;
import dev.tamboui.css.engine.StyleEngine;
import dev.tamboui.style.MouseCursor;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests for CSS {@code cursor} property parsing, cascade, and inheritance behavior.
 */
class MouseCursorCssTest {

    @Test
    @DisplayName("parses valid cursor values case-insensitively")
    void parsesValidCursorValues() {
        StyleEngine engine = StyleEngine.create();
        engine.addStylesheet(
                "Panel { cursor: pointer; }\n"
                        + "#divider { cursor: COL-RESIZE; }\n"
                        + ".busy { cursor: wait; }\n"
        );

        CssStyleResolver panelStyle = engine.resolve(element("Panel", null, Collections.emptySet()),
                PseudoClassState.NONE, Collections.emptyList());
        CssStyleResolver dividerStyle = engine.resolve(element("Panel", "divider", Collections.emptySet()),
                PseudoClassState.NONE, Collections.emptyList());
        CssStyleResolver busyStyle = engine.resolve(element("Text", null, Collections.singleton("busy")),
                PseudoClassState.NONE, Collections.emptyList());

        assertThat(panelStyle.cursor()).contains(MouseCursor.POINTER);
        assertThat(dividerStyle.cursor()).contains(MouseCursor.COL_RESIZE);
        assertThat(busyStyle.cursor()).contains(MouseCursor.WAIT);
    }

    @Test
    @DisplayName("ignores invalid cursor property values")
    void ignoresInvalidCursorValue() {
        StyleEngine engine = StyleEngine.create();
        engine.addStylesheet("Panel { cursor: not-a-real-cursor; }");

        CssStyleResolver resolved = engine.resolve(element("Panel", null, Collections.emptySet()),
                PseudoClassState.NONE, Collections.emptyList());

        assertThat(resolved.cursor()).isEmpty();
    }

    @Test
    @DisplayName("cursor is not implicitly inherited via withFallback, but explicit inherit works")
    void cursorInheritanceBehavior() {
        StyleEngine engine = StyleEngine.create();
        engine.addStylesheet(
                "Panel { cursor: pointer; }\n"
                        + "Text.explicit-inherit { cursor: inherit; }\n"
        );

        CssStyleResolver parent = engine.resolve(element("Panel", null, Collections.emptySet()),
                PseudoClassState.NONE, Collections.emptyList());
        CssStyleResolver plainChild = engine.resolve(element("Text", null, Collections.emptySet()),
                PseudoClassState.NONE, Collections.emptyList()).withFallback(parent);
        CssStyleResolver inheritingChild = engine.resolve(
                element("Text", null, Collections.singleton("explicit-inherit")),
                PseudoClassState.NONE, Collections.emptyList()).withFallback(parent);

        assertThat(parent.cursor()).contains(MouseCursor.POINTER);
        assertThat(plainChild.cursor()).isEmpty();
        assertThat(inheritingChild.cursor()).contains(MouseCursor.POINTER);
    }

    private static Styleable element(String type, String id, Set<String> classes) {
        return new Styleable() {
            @Override
            public String styleType() {
                return type;
            }

            @Override
            public Optional<String> cssId() {
                return Optional.ofNullable(id);
            }

            @Override
            public Set<String> cssClasses() {
                return classes;
            }

            @Override
            public Optional<Styleable> cssParent() {
                return Optional.empty();
            }
        };
    }
}
