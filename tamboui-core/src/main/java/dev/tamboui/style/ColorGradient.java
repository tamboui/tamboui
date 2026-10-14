/*
 * Copyright TamboUI Contributors
 * SPDX-License-Identifier: MIT
 */
package dev.tamboui.style;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * An immutable multi-stop color gradient for mapping normalized values in {@code [0.0, 1.0]}
 * to interpolated {@link Color}s.
 * <p>
 * Gradients are defined as a sequence of positioned {@link Stop}s (each with a position in
 * {@code [0.0, 1.0]} and a {@link Color}) and an interpolation {@link ColorSpace}. Equidistant
 * factory methods such as {@link #of(Color...)} and {@link #of(List)} distribute stops evenly
 * across {@code [0.0, 1.0]} using {@link ColorSpace#HSL} by default to avoid muddy midtones.
 *
 * <pre>{@code
 * // Equidistant stops (HSL interpolation by default)
 * ColorGradient heatmap = ColorGradient.of(Color.GREEN, Color.YELLOW, Color.RED);
 * Color low = heatmap.at(0.0);    // Color.GREEN
 * Color mid = heatmap.at(0.5);    // Color.YELLOW
 * Color high = heatmap.at(1.0);   // Color.RED
 *
 * // Explicit positioned stops and color space
 * ColorGradient threshold = ColorGradient.builder()
 *     .colorSpace(ColorGradient.ColorSpace.RGB)
 *     .stop(0.0, Color.GREEN)
 *     .stop(0.8, Color.YELLOW)
 *     .stop(1.0, Color.RED)
 *     .build();
 * }</pre>
 */
public final class ColorGradient {

    /**
     * Color space used when interpolating between adjacent gradient stops.
     */
    public enum ColorSpace {
        /**
         * Hue-Saturation-Lightness interpolation (default).
         * Preserves saturation and avoids muddy grey midtones on multi-hue transitions.
         */
        HSL,
        /**
         * Hue-Saturation-Value interpolation.
         */
        HSV,
        /**
         * Linear RGB component interpolation.
         */
        RGB
    }

    /**
     * A positioned color stop in a {@link ColorGradient}.
     */
    public static final class Stop {
        private final double position;
        private final Color color;

        private Stop(double position, Color color) {
            if (Double.isNaN(position) || position < 0.0 || position > 1.0) {
                throw new IllegalArgumentException(
                        "Stop position must be in [0.0, 1.0], got: " + position);
            }
            this.position = position;
            this.color = Objects.requireNonNull(color, "Stop color must not be null");
        }

        /**
         * Creates a gradient stop at the given normalized position.
         *
         * @param position normalized position in {@code [0.0, 1.0]}
         * @param color    the color at this position
         * @return a new gradient stop
         */
        public static Stop of(double position, Color color) {
            return new Stop(position, color);
        }

        /**
         * Returns the normalized stop position in {@code [0.0, 1.0]}.
         *
         * @return the stop position
         */
        public double position() {
            return position;
        }

        /**
         * Returns the color at this stop.
         *
         * @return the stop color
         */
        public Color color() {
            return color;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof Stop)) {
                return false;
            }
            Stop stop = (Stop) o;
            return Double.compare(stop.position, position) == 0 && color.equals(stop.color);
        }

        @Override
        public int hashCode() {
            return Objects.hash(position, color);
        }

        @Override
        public String toString() {
            return "Stop[position=" + position + ", color=" + color + "]";
        }
    }

    private final List<Stop> stops;
    private final ColorSpace colorSpace;

    private ColorGradient(List<Stop> stops, ColorSpace colorSpace) {
        this.stops = Collections.unmodifiableList(stops);
        this.colorSpace = Objects.requireNonNull(colorSpace, "colorSpace must not be null");
    }

    /**
     * Creates a gradient with evenly distributed color stops using {@link ColorSpace#HSL}.
     *
     * @param stops the color stops (must contain at least one non-null color)
     * @return a new color gradient
     * @throws NullPointerException     if {@code stops} or any element is null
     * @throws IllegalArgumentException if {@code stops} is empty
     */
    public static ColorGradient of(Color... stops) {
        return of(ColorSpace.HSL, stops);
    }

    /**
     * Creates a gradient with evenly distributed color stops using {@link ColorSpace#HSL}.
     *
     * @param stops the color stops (must contain at least one non-null color)
     * @return a new color gradient
     * @throws NullPointerException     if {@code stops} or any element is null
     * @throws IllegalArgumentException if {@code stops} is empty
     */
    public static ColorGradient of(List<Color> stops) {
        return of(ColorSpace.HSL, stops);
    }

    /**
     * Creates a gradient with evenly distributed color stops in the given color space.
     *
     * @param colorSpace the interpolation color space
     * @param stops      the color stops (must contain at least one non-null color)
     * @return a new color gradient
     * @throws NullPointerException     if {@code colorSpace}, {@code stops}, or any element is null
     * @throws IllegalArgumentException if {@code stops} is empty
     */
    public static ColorGradient of(ColorSpace colorSpace, Color... stops) {
        Objects.requireNonNull(stops, "stops must not be null");
        return of(colorSpace, Arrays.asList(stops));
    }

    /**
     * Creates a gradient with evenly distributed color stops in the given color space.
     *
     * @param colorSpace the interpolation color space
     * @param stops      the color stops (must contain at least one non-null color)
     * @return a new color gradient
     * @throws NullPointerException     if {@code colorSpace}, {@code stops}, or any element is null
     * @throws IllegalArgumentException if {@code stops} is empty
     */
    public static ColorGradient of(ColorSpace colorSpace, List<Color> stops) {
        Objects.requireNonNull(colorSpace, "colorSpace must not be null");
        Objects.requireNonNull(stops, "stops must not be null");
        if (stops.isEmpty()) {
            throw new IllegalArgumentException("ColorGradient requires at least one color stop");
        }
        List<Stop> positioned = new ArrayList<>(stops.size());
        int count = stops.size();
        for (int i = 0; i < count; i++) {
            Color c = Objects.requireNonNull(stops.get(i), "Gradient stop at index " + i + " must not be null");
            double position = count == 1 ? 0.0 : (double) i / (count - 1);
            positioned.add(Stop.of(position, c));
        }
        return new ColorGradient(positioned, colorSpace);
    }

    /**
     * Creates a gradient from explicit positioned stops using {@link ColorSpace#HSL}.
     *
     * @param stops the positioned stops (must contain at least one non-null stop)
     * @return a new color gradient
     */
    public static ColorGradient ofStops(Stop... stops) {
        return ofStops(ColorSpace.HSL, stops);
    }

    /**
     * Creates a gradient from explicit positioned stops using {@link ColorSpace#HSL}.
     *
     * @param stops the positioned stops (must contain at least one non-null stop)
     * @return a new color gradient
     */
    public static ColorGradient ofStops(List<Stop> stops) {
        return ofStops(ColorSpace.HSL, stops);
    }

    /**
     * Creates a gradient from explicit positioned stops in the given color space.
     *
     * @param colorSpace the interpolation color space
     * @param stops      the positioned stops (must contain at least one non-null stop)
     * @return a new color gradient
     */
    public static ColorGradient ofStops(ColorSpace colorSpace, Stop... stops) {
        Objects.requireNonNull(stops, "stops must not be null");
        return ofStops(colorSpace, Arrays.asList(stops));
    }

    /**
     * Creates a gradient from explicit positioned stops in the given color space.
     *
     * @param colorSpace the interpolation color space
     * @param stops      the positioned stops (must contain at least one non-null stop)
     * @return a new color gradient
     */
    public static ColorGradient ofStops(ColorSpace colorSpace, List<Stop> stops) {
        Objects.requireNonNull(colorSpace, "colorSpace must not be null");
        Objects.requireNonNull(stops, "stops must not be null");
        if (stops.isEmpty()) {
            throw new IllegalArgumentException("ColorGradient requires at least one stop");
        }
        List<Stop> sorted = new ArrayList<>(stops.size());
        for (int i = 0; i < stops.size(); i++) {
            Stop stop = Objects.requireNonNull(stops.get(i), "Gradient stop at index " + i + " must not be null");
            sorted.add(stop);
        }
        sorted.sort(Comparator.comparingDouble(Stop::position));
        return new ColorGradient(sorted, colorSpace);
    }

    /**
     * Creates a new builder for constructing a positioned {@link ColorGradient}.
     *
     * @return a new builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Returns the immutable list of positioned color stops sorted by position.
     *
     * @return the color stops
     */
    public List<Stop> stops() {
        return stops;
    }

    /**
     * Returns the colors of the stops in order.
     *
     * @return the stop colors
     */
    public List<Color> colors() {
        List<Color> colors = new ArrayList<>(stops.size());
        for (Stop stop : stops) {
            colors.add(stop.color());
        }
        return Collections.unmodifiableList(colors);
    }

    /**
     * Returns the interpolation color space used by this gradient.
     *
     * @return the interpolation color space
     */
    public ColorSpace colorSpace() {
        return colorSpace;
    }

    /**
     * Returns a copy of this gradient using the specified interpolation color space.
     *
     * @param colorSpace the interpolation color space
     * @return a gradient with the same stops and the given color space
     */
    public ColorGradient colorSpace(ColorSpace colorSpace) {
        Objects.requireNonNull(colorSpace, "colorSpace must not be null");
        if (this.colorSpace == colorSpace) {
            return this;
        }
        return new ColorGradient(stops, colorSpace);
    }

    /**
     * Samples the gradient at the specified normalized ratio.
     * <p>
     * Values outside {@code [0.0, 1.0]} are clamped. {@link Double#NaN} is treated as {@code 0.0}.
     *
     * @param ratio the position along the gradient in {@code [0.0, 1.0]}
     * @return the interpolated color at that position
     */
    public Color at(double ratio) {
        double clamped = Double.isNaN(ratio) ? 0.0 : Math.max(0.0, Math.min(1.0, ratio));

        if (stops.size() == 1 || clamped <= stops.get(0).position()) {
            return stops.get(0).color();
        }
        Stop last = stops.get(stops.size() - 1);
        if (clamped >= last.position()) {
            return last.color();
        }

        for (int i = 0; i < stops.size() - 1; i++) {
            Stop left = stops.get(i);
            Stop right = stops.get(i + 1);
            if (clamped <= right.position()) {
                double span = right.position() - left.position();
                if (span <= 0.0) {
                    return right.color();
                }
                double t = (clamped - left.position()) / span;
                if (t <= 0.0) {
                    return left.color();
                }
                if (t >= 1.0) {
                    return right.color();
                }
                return interpolate(left.color(), right.color(), t);
            }
        }
        return last.color();
    }

    /**
     * Samples the gradient at the specified normalized ratio.
     *
     * @param ratio the position along the gradient in {@code [0.0, 1.0]}
     * @return the interpolated color at that position
     */
    public Color at(float ratio) {
        return at((double) ratio);
    }

    private Color interpolate(Color from, Color to, double t) {
        switch (colorSpace) {
            case HSL:
                return ColorMath.lerpHsl(from, to, (float) t);
            case HSV:
                return ColorMath.lerpHsv(from, to, (float) t);
            case RGB:
            default:
                return ColorMath.lerpRgb(from, to, t);
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ColorGradient)) {
            return false;
        }
        ColorGradient that = (ColorGradient) o;
        return colorSpace == that.colorSpace && stops.equals(that.stops);
    }

    @Override
    public int hashCode() {
        return Objects.hash(stops, colorSpace);
    }

    @Override
    public String toString() {
        return "ColorGradient[colorSpace=" + colorSpace + ", stops=" + stops + "]";
    }

    /**
     * Builder for constructing {@link ColorGradient} instances with explicit positioned stops.
     */
    public static final class Builder {
        private final List<Stop> stops = new ArrayList<>();
        private ColorSpace colorSpace = ColorSpace.HSL;

        private Builder() {
        }

        /**
         * Sets the interpolation color space. Defaults to {@link ColorSpace#HSL}.
         *
         * @param colorSpace the interpolation color space
         * @return this builder
         */
        public Builder colorSpace(ColorSpace colorSpace) {
            this.colorSpace = Objects.requireNonNull(colorSpace, "colorSpace must not be null");
            return this;
        }

        /**
         * Adds a color stop at the given normalized position.
         *
         * @param position normalized position in {@code [0.0, 1.0]}
         * @param color    the stop color
         * @return this builder
         */
        public Builder stop(double position, Color color) {
            stops.add(Stop.of(position, color));
            return this;
        }

        /**
         * Adds a positioned stop.
         *
         * @param stop the stop
         * @return this builder
         */
        public Builder stop(Stop stop) {
            stops.add(Objects.requireNonNull(stop, "stop must not be null"));
            return this;
        }

        /**
         * Adds positioned stops.
         *
         * @param stops the stops
         * @return this builder
         */
        public Builder stops(Stop... stops) {
            Objects.requireNonNull(stops, "stops must not be null");
            for (Stop stop : stops) {
                this.stops.add(Objects.requireNonNull(stop, "stop must not be null"));
            }
            return this;
        }

        /**
         * Builds the gradient, sorting stops by position.
         *
         * @return the built {@link ColorGradient}
         * @throws IllegalStateException if no stops were added
         */
        public ColorGradient build() {
            if (stops.isEmpty()) {
                throw new IllegalStateException("ColorGradient requires at least one stop");
            }
            return ofStops(colorSpace, stops);
        }
    }
}
