package dev.tamboui.style;

import java.util.Locale;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for {@link MouseCursor}, {@link MouseCursorConverter}, and {@link StandardProperties#CURSOR}.
 */
class MouseCursorTest {

    @Test
    @DisplayName("every enum constant round-trips through cssName and fromName")
    void roundTripsAllConstants() {
        for (MouseCursor cursor : MouseCursor.values()) {
            assertThat(cursor.cssName()).isNotBlank();
            assertThat(MouseCursor.fromName(cursor.cssName())).contains(cursor);
            assertThat(MouseCursor.fromName("  " + cursor.cssName().toUpperCase(Locale.ROOT) + "  "))
                    .contains(cursor);
        }
    }

    @Test
    @DisplayName("fromName is locale-independent across all available locales")
    void fromNameIsLocaleIndependent() {
        Locale original = Locale.getDefault();
        try {
            for (Locale locale : Locale.getAvailableLocales()) {
                Locale.setDefault(locale);
                assertThat(MouseCursor.fromName("WAIT")).contains(MouseCursor.WAIT);
                assertThat(MouseCursor.fromName("COL-RESIZE")).contains(MouseCursor.COL_RESIZE);
                assertThat(MouseCursor.fromName("POINTER")).contains(MouseCursor.POINTER);
                assertThat(MouseCursor.fromName("ZOOM-IN")).contains(MouseCursor.ZOOM_IN);
            }
        } finally {
            Locale.setDefault(original);
        }
    }

    @Test
    @DisplayName("fromName rejects null, blank, and unknown values")
    void rejectsInvalidValues() {
        assertThat(MouseCursor.fromName(null)).isEmpty();
        assertThat(MouseCursor.fromName("")).isEmpty();
        assertThat(MouseCursor.fromName("   ")).isEmpty();
        assertThat(MouseCursor.fromName("unknown-cursor")).isEmpty();
        assertThat(MouseCursor.fromName("col_resize")).isEmpty();
    }

    @Test
    @DisplayName("MouseCursorConverter delegates to MouseCursor.fromName")
    void converterDelegates() {
        assertThat(MouseCursorConverter.INSTANCE.convert("col-resize")).contains(MouseCursor.COL_RESIZE);
        assertThat(MouseCursorConverter.INSTANCE.convert("text")).contains(MouseCursor.TEXT);
        assertThat(MouseCursorConverter.INSTANCE.convert("bogus")).isEmpty();
        assertThat(MouseCursorConverter.INSTANCE.convert(null)).isEmpty();
    }

    @Test
    @DisplayName("StandardProperties registers non-inheritable cursor property")
    void standardPropertyRegistered() {
        assertThat(StandardProperties.byName("cursor")).contains(StandardProperties.CURSOR);
        assertThat(PropertyRegistry.byName("cursor")).contains(StandardProperties.CURSOR);
        assertThat(StandardProperties.CURSOR.isInheritable()).isFalse();
        assertThat(StandardProperties.CURSOR.convert("grab")).contains(MouseCursor.GRAB);
    }
}
