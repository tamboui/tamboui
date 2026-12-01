/*
 * Copyright TamboUI Contributors
 * SPDX-License-Identifier: MIT
 */
package dev.tamboui.style;

import java.util.Arrays;
import java.util.Collections;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class ColorGradientTest {

    @Test
    @DisplayName("Validation rejects null, empty, null-containing, or out-of-range stops")
    void validation() {
        assertThatNullPointerException()
            .isThrownBy(() -> ColorGradient.of((Color[]) null));
        assertThatIllegalArgumentException()
            .isThrownBy(ColorGradient::of);
        assertThatNullPointerException()
            .isThrownBy(() -> ColorGradient.of(Color.RED, null));

        assertThatNullPointerException()
            .isThrownBy(() -> ColorGradient.of(Collections.singletonList(null)));
        assertThatIllegalArgumentException()
            .isThrownBy(() -> ColorGradient.of(Collections.emptyList()));

        assertThatIllegalArgumentException()
            .isThrownBy(() -> ColorGradient.Stop.of(-0.1, Color.RED));
        assertThatIllegalArgumentException()
            .isThrownBy(() -> ColorGradient.Stop.of(1.1, Color.RED));
        assertThatIllegalArgumentException()
            .isThrownBy(() -> ColorGradient.Stop.of(Double.NaN, Color.RED));
        assertThatNullPointerException()
            .isThrownBy(() -> ColorGradient.Stop.of(0.5, null));
        assertThatIllegalStateException()
            .isThrownBy(() -> ColorGradient.builder().build());
    }

    @Test
    @DisplayName("Single stop gradient returns that stop for all ratios")
    void singleStop() {
        ColorGradient gradient = ColorGradient.of(Color.CYAN);

        assertThat(gradient.colors()).containsExactly(Color.CYAN);
        assertThat(gradient.stops()).containsExactly(ColorGradient.Stop.of(0.0, Color.CYAN));
        assertThat(gradient.at(0.0)).isEqualTo(Color.CYAN);
        assertThat(gradient.at(0.5)).isEqualTo(Color.CYAN);
        assertThat(gradient.at(1.0)).isEqualTo(Color.CYAN);
        assertThat(gradient.at(-1.0)).isEqualTo(Color.CYAN);
        assertThat(gradient.at(2.0)).isEqualTo(Color.CYAN);
        assertThat(gradient.at(Double.NaN)).isEqualTo(Color.CYAN);
    }

    @Test
    @DisplayName("RGB color space interpolates linearly between endpoints")
    void rgbColorSpace() {
        Color black = Color.rgb(0, 0, 0);
        Color white = Color.rgb(200, 100, 50);
        ColorGradient gradient = ColorGradient.of(ColorGradient.ColorSpace.RGB, black, white);

        assertThat(gradient.colorSpace()).isEqualTo(ColorGradient.ColorSpace.RGB);
        assertThat(gradient.at(0.0).toRgb()).isEqualTo(Color.rgb(0, 0, 0));
        assertThat(gradient.at(1.0).toRgb()).isEqualTo(Color.rgb(200, 100, 50));
        assertThat(gradient.at(0.5).toRgb()).isEqualTo(Color.rgb(100, 50, 25));

        // Clamping
        assertThat(gradient.at(-0.2).toRgb()).isEqualTo(Color.rgb(0, 0, 0));
        assertThat(gradient.at(1.5).toRgb()).isEqualTo(Color.rgb(200, 100, 50));
        assertThat(gradient.at(Double.NaN).toRgb()).isEqualTo(Color.rgb(0, 0, 0));

        // Float overload
        assertThat(gradient.at(0.5f).toRgb()).isEqualTo(Color.rgb(100, 50, 25));
    }

    @Test
    @DisplayName("Default HSL interpolation avoids muddy midtones across green-to-red")
    void defaultHslInterpolation() {
        Color green = Color.rgb(0, 255, 0);
        Color red = Color.rgb(255, 0, 0);
        ColorGradient gradient = ColorGradient.of(green, red);

        assertThat(gradient.colorSpace()).isEqualTo(ColorGradient.ColorSpace.HSL);
        assertThat(gradient.at(0.0).toRgb()).isEqualTo(green);
        assertThat(gradient.at(1.0).toRgb()).isEqualTo(red);

        // Perceptual HSL midpoint between green (120°) and red (0°) passes through bright yellow
        Color.Rgb mid = gradient.at(0.5).toRgb();
        assertThat(mid.r()).isGreaterThan(240);
        assertThat(mid.g()).isGreaterThan(240);
        assertThat(mid.b()).isLessThan(15);

        // Compare with HSV mode and colorSpace(...) copy
        ColorGradient hsv = gradient.colorSpace(ColorGradient.ColorSpace.HSV);
        assertThat(hsv.colorSpace()).isEqualTo(ColorGradient.ColorSpace.HSV);
        assertThat(hsv.at(0.5).toRgb().r()).isGreaterThan(240);
    }

    @Test
    @DisplayName("Three-stop gradient distributes stops evenly across [0.0, 1.0]")
    void threeStops() {
        Color green = Color.rgb(0, 200, 0);
        Color yellow = Color.rgb(200, 200, 0);
        Color red = Color.rgb(200, 0, 0);
        ColorGradient gradient = ColorGradient.of(ColorGradient.ColorSpace.RGB, green, yellow, red);

        assertThat(gradient.at(0.0).toRgb()).isEqualTo(green.toRgb());
        assertThat(gradient.at(0.5).toRgb()).isEqualTo(yellow.toRgb());
        assertThat(gradient.at(1.0).toRgb()).isEqualTo(red.toRgb());

        // 0.25 is midpoint between green and yellow
        assertThat(gradient.at(0.25).toRgb()).isEqualTo(Color.rgb(100, 200, 0));
        // 0.75 is midpoint between yellow and red
        assertThat(gradient.at(0.75).toRgb()).isEqualTo(Color.rgb(200, 100, 0));
    }

    @Test
    @DisplayName("Positioned stops support non-uniform segments, sorting, and hard stops")
    void positionedStops() {
        ColorGradient gradient = ColorGradient.builder()
            .colorSpace(ColorGradient.ColorSpace.RGB)
            .stop(1.0, Color.rgb(200, 0, 0))
            .stop(0.2, Color.rgb(0, 200, 0))
            .stop(0.8, Color.rgb(200, 200, 0))
            .build();

        // Clamped below first stop and above last stop
        assertThat(gradient.at(0.0).toRgb()).isEqualTo(Color.rgb(0, 200, 0));
        assertThat(gradient.at(0.2).toRgb()).isEqualTo(Color.rgb(0, 200, 0));
        // Midpoint of [0.2, 0.8] is 0.5 -> midpoint between (0,200,0) and (200,200,0)
        assertThat(gradient.at(0.5).toRgb()).isEqualTo(Color.rgb(100, 200, 0));
        // Midpoint of [0.8, 1.0] is 0.9
        assertThat(gradient.at(0.9).toRgb()).isEqualTo(Color.rgb(200, 100, 0));

        // Hard stop at 0.5
        ColorGradient hardStop = ColorGradient.ofStops(
            ColorGradient.ColorSpace.RGB,
            ColorGradient.Stop.of(0.0, Color.rgb(0, 0, 0)),
            ColorGradient.Stop.of(0.5, Color.rgb(0, 0, 0)),
            ColorGradient.Stop.of(0.5, Color.rgb(200, 200, 200)),
            ColorGradient.Stop.of(1.0, Color.rgb(200, 200, 200))
        );
        assertThat(hardStop.at(0.49).toRgb()).isEqualTo(Color.rgb(0, 0, 0));
        assertThat(hardStop.at(0.51).toRgb()).isEqualTo(Color.rgb(200, 200, 200));
    }

    @Test
    @DisplayName("equals, hashCode, and toString")
    void equalityAndString() {
        ColorGradient g1 = ColorGradient.of(Color.RED, Color.BLUE);
        ColorGradient g2 = ColorGradient.of(Arrays.asList(Color.RED, Color.BLUE));
        ColorGradient g3 = ColorGradient.of(Color.RED, Color.GREEN);
        ColorGradient g4 = g1.colorSpace(ColorGradient.ColorSpace.RGB);

        assertThat(g1).isEqualTo(g2);
        assertThat(g1.hashCode()).isEqualTo(g2.hashCode());
        assertThat(g1).isNotEqualTo(g3);
        assertThat(g1).isNotEqualTo(g4);
        assertThat(g1.toString()).contains("ColorGradient");
    }
}
