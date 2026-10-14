/*
 * Copyright TamboUI Contributors
 * SPDX-License-Identifier: MIT
 */
package dev.tamboui.style;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Converts a whitespace-separated list of color tokens to a {@link ColorGradient}.
 * <p>
 * Each token is parsed via {@link ColorConverter#INSTANCE}, respecting parentheses so functional
 * notations such as {@code rgb(0, 255, 0)} are preserved as single stops.
 * <p>
 * Example: {@code "green yellow red"} &rarr; {@code ColorGradient.of(Color.GREEN, Color.YELLOW, Color.RED)}
 */
public final class ColorGradientConverter implements PropertyConverter<ColorGradient> {

    /**
     * Singleton instance of the color gradient converter.
     */
    public static final ColorGradientConverter INSTANCE = new ColorGradientConverter();

    private ColorGradientConverter() {
    }

    @Override
    public Optional<ColorGradient> convert(String value) {
        if (value == null || value.trim().isEmpty()) {
            return Optional.empty();
        }

        List<String> tokens = tokenize(value);
        if (tokens == null || tokens.isEmpty()) {
            return Optional.empty();
        }

        List<Color> colors = new ArrayList<>(tokens.size());
        for (String token : tokens) {
            Optional<Color> parsed = ColorConverter.INSTANCE.convert(token);
            if (!parsed.isPresent()) {
                return Optional.empty();
            }
            colors.add(parsed.get());
        }
        return Optional.of(ColorGradient.of(colors));
    }

    private static List<String> tokenize(String value) {
        List<String> tokens = new ArrayList<>();
        int depth = 0;
        int start = -1;

        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '(') {
                if (start < 0) {
                    start = i;
                }
                depth++;
            } else if (c == ')') {
                depth--;
                if (depth < 0) {
                    return null;
                }
            } else if (Character.isWhitespace(c) && depth == 0) {
                if (start >= 0) {
                    tokens.add(value.substring(start, i));
                    start = -1;
                }
            } else if (start < 0) {
                start = i;
            }
        }

        if (depth != 0) {
            return null;
        }
        if (start >= 0) {
            tokens.add(value.substring(start));
        }
        return tokens;
    }
}
