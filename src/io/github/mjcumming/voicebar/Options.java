// SPDX-License-Identifier: MIT
package io.github.mjcumming.voicebar;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The plugin's settings, read once and never changed. Anything missing or odd falls back to its default. */
final class Options {
    /** Kiosk Satellite's own bar colors. */
    static final int[] ORIGINAL = {0xFF18BCF2, 0xFFF2B705, 0xFF3FBF5F, 0xFFE8604C};

    static final String WEATHER_WORDS = "weather, forecast, raining, snowing, will it rain, will it snow, going to rain, going to snow, any rain, any snow, chance of rain, chance of snow, umbrella, windy, temperature outside, cold outside, warm outside, hot outside";

    final String style;
    final String behind;
    final boolean stateWord;
    final String listening;
    final String thinking;
    final String answering;
    /** How fast the bar moves by itself: 1, 0.5 or 0. */
    final float speed;
    final String position;
    final int edge;
    /** A share of the screen's width, from 0.2 to 1. */
    final float width;
    /** The bar's height in dp. */
    final int thickness;
    final String colors;
    final int[] bar;
    final int card;
    /** Shows the question above the answer. */
    final boolean question;
    /** A weather entity, or empty for no weather card. */
    final String weather;
    final List<String> weatherWords;
    final List<String> noCardWords;
    /** How long the weather card stays after the answer has gone, in seconds. */
    final int weatherSeconds;
    final int text;

    Options(Map<String, Object> from) {
        style = text(from, "style", "Voice lines");
        behind = text(from, "behind", "Card");
        stateWord = !Boolean.FALSE.equals(from.get("stateWord"));
        listening = text(from, "listening", "Listening");
        thinking = text(from, "thinking", "Thinking");
        answering = text(from, "answering", "Answering");
        String movement = text(from, "speed", "Normal");
        speed = "Still".equals(movement) ? 0 : "Slow".equals(movement) ? 0.5f : 1;
        position = text(from, "position", "Middle");
        edge = number(from, "edge", 48, 0, 400);
        width = number(from, "width", 50, 20, 100) / 100f;
        thickness = number(from, "thickness", 72, 6, 160);
        colors = text(from, "colors", "Kiosk theme");
        bar = rows(from.get("bar"));
        question = !Boolean.FALSE.equals(from.get("question"));
        String entity = text(from, "weather", "");
        weather = entity.startsWith("weather.") ? entity : "";
        weatherWords = phrases(text(from, "weatherWords", WEATHER_WORDS));
        noCardWords = phrases(text(from, "noCardWords", ""));
        weatherSeconds = number(from, "weatherSeconds", 0, 0, 120);
        card = color(from.get("card"), 0xFF1A2133);
        text = color(from.get("text"), 0xFFF5F0E6);
    }

    boolean ownColors() { return "My colors".equals(colors); }

    static int color(Object value, int otherwise) {
        if (!(value instanceof String) || !((String) value).matches("#[0-9A-Fa-f]{6}")) return otherwise;
        return 0xFF000000 | Integer.parseInt(((String) value).substring(1), 16);
    }

    /** The color at t, from 0 to 1, along the list, blended between neighbours. */
    static int blend(int[] list, float t) {
        if (list.length == 1) return list[0];
        float at = Math.max(0, Math.min(1, t)) * (list.length - 1);
        int left = Math.min(list.length - 2, (int) at);
        float part = at - left;
        int mixed = 0xFF;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int a = list[left] >> shift & 0xFF, b = list[left + 1] >> shift & 0xFF;
            mixed = mixed << 8 | Math.round(a + (b - a) * part);
        }
        return mixed;
    }

    private static int[] rows(Object value) {
        List<Integer> found = new ArrayList<>();
        for (Object row : value instanceof List ? (List<?>) value : Collections.emptyList()) {
            if (row instanceof Map) found.add(color(((Map<?, ?>) row).get("color"), 0xFF4FC3F7));
        }
        if (found.isEmpty()) return new int[] {0xFF4FC3F7, 0xFFC3B4FF};
        int[] list = new int[found.size()];
        for (int i = 0; i < list.length; i++) list[i] = found.get(i);
        return list;
    }

    static List<String> phrases(String list) {
        List<String> found = new ArrayList<>();
        for (String phrase : list.toLowerCase(Locale.ROOT).split(",")) if (!phrase.trim().isEmpty()) found.add(phrase.trim());
        return found;
    }

    private static String text(Map<String, Object> from, String key, String otherwise) {
        Object value = from.get(key);
        return value instanceof String ? (String) value : otherwise;
    }

    private static int number(Map<String, Object> from, String key, int otherwise, int min, int max) {
        Object value = from.get(key);
        return value instanceof Number ? Math.max(min, Math.min(max, ((Number) value).intValue())) : otherwise;
    }
}
