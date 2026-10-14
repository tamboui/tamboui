/*
 * Copyright TamboUI Contributors
 * SPDX-License-Identifier: MIT
 */
package dev.tamboui.style;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ColorGradientConverterTest {

    @Test
    @DisplayName("Converts whitespace-separated color tokens to equidistant ColorGradient")
    void convertsValidTokens() {
        Optional<ColorGradient> two = ColorGradientConverter.INSTANCE.convert("green red");
        assertThat(two).contains(ColorGradient.of(Color.GREEN, Color.RED));

        Optional<ColorGradient> three = ColorGradientConverter.INSTANCE.convert("  green   yellow  red ");
        assertThat(three).contains(ColorGradient.of(Color.GREEN, Color.YELLOW, Color.RED));

        Optional<ColorGradient> four = ColorGradientConverter.INSTANCE.convert("#00ff00 cyan yellow #ff0000");
        assertThat(four).contains(ColorGradient.of(
            Color.rgb(0, 255, 0), Color.CYAN, Color.YELLOW, Color.rgb(255, 0, 0)));
    }

    @Test
    @DisplayName("Preserves spaces inside functional colors such as rgb(...)")
    void preservesSpacesInsideParens() {
        Optional<ColorGradient> gradient =
            ColorGradientConverter.INSTANCE.convert("rgb(0, 255, 0) yellow rgb(255, 0, 0)");
        assertThat(gradient).contains(ColorGradient.of(
            Color.rgb(0, 255, 0), Color.YELLOW, Color.rgb(255, 0, 0)));
    }

    @Test
    @DisplayName("Rejects null, blank, malformed, or invalid color values")
    void rejectsInvalidValues() {
        assertThat(ColorGradientConverter.INSTANCE.convert(null)).isEmpty();
        assertThat(ColorGradientConverter.INSTANCE.convert("")).isEmpty();
        assertThat(ColorGradientConverter.INSTANCE.convert("   ")).isEmpty();
        assertThat(ColorGradientConverter.INSTANCE.convert("green notacolor red")).isEmpty();
        assertThat(ColorGradientConverter.INSTANCE.convert("rgb(0, 255, 0 red")).isEmpty();
        assertThat(ColorGradientConverter.INSTANCE.convert("green ) red")).isEmpty();
    }
}
