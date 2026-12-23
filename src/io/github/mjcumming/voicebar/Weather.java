// SPDX-License-Identifier: MIT
package io.github.mjcumming.voicebar;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** What the weather card shows, read from a Home Assistant weather entity and its forecasts. */
final class Weather {
    static final int COLUMNS = 5;
    private static final int HOURS_APART = 3;
    /** What can follow "in", "at" or "for" and still mean the weather at home. */
    private static final Set<String> TIMES = new HashSet<>(Arrays.asList("morning", "afternoon", "evening", "night", "noon",
            "tonight", "today", "tomorrow", "week", "weekend", "hour", "hours", "few", "next", "rest", "coming", "day", "days", "now",
            "moment", "home", "house", "outside", "here", "me", "us", "this", "minutes", "couple", "monday", "tuesday", "wednesday",
            "thursday", "friday", "saturday", "sunday", "christmas"));
    private static final Pattern PLACE = Pattern.compile("\\b(?:in|at|for)\\s+(?:(?:the|a|an|my|our)\\s+)?([\\p{L}\\d]+)");
    private static final Pattern DAYS = Pattern.compile("\\b(tomorrow|week|weekend|days?|\\w+day)\\b");

    static final class Column {
        final String label, icon, value, note;

        Column(String label, String icon, String value, String note) {
            this.label = label;
            this.icon = icon;
            this.value = value;
            this.note = note;
        }
    }

    /** Now is empty when the columns are days. */
    final String icon, now, range;
    final List<Column> columns;

    private Weather(String icon, String now, String range, List<Column> columns) {
        this.icon = icon;
        this.now = now;
        this.range = range;
        this.columns = columns;
    }

    /** Whether the question is about the weather at home. Another place would get the wrong card, so it gets none. */
    static boolean asked(String question, List<String> words, List<String> places) {
        String said = question.toLowerCase(Locale.ROOT);
        if (!has(said, words) || has(said, places)) return false;
        Matcher place = PLACE.matcher(said);
        while (place.find()) {
            String next = place.group(1);
            if (!TIMES.contains(next) && !Character.isDigit(next.charAt(0))) return false;
        }
        return true;
    }

    /** Whether the answer is better served by days than by hours. "Today" ends in day too, but is about hours. */
    static boolean days(String question) {
        Matcher day = DAYS.matcher(question.toLowerCase(Locale.ROOT));
        while (day.find()) if (!day.group(1).equals("today")) return true;
        return false;
    }

    private static boolean has(String said, List<String> phrases) {
        for (String phrase : phrases) {
            if (Pattern.compile("(?<![\\p{L}\\d])" + Pattern.quote(phrase) + "(?![\\p{L}\\d])").matcher(said).find()) return true;
        }
        return false;
    }

    /** The card, or null while the entity has nothing to show. */
    static Weather of(Map<?, ?> entity, List<?> daily, List<?> hourly, boolean byDay, boolean clock24, Locale locale, long now) {
        Object state = entity.get("state");
        Object given = entity.get("attributes");
        Map<?, ?> attributes = given instanceof Map ? (Map<?, ?>) given : Collections.emptyMap();
        String current = degrees(attributes.get("temperature"));
        if (!"available".equals(entity.get("status")) || !(state instanceof String) || current.isEmpty()) return null;
        String range = "";
        if (!daily.isEmpty() && daily.get(0) instanceof Map) {
            Map<?, ?> first = (Map<?, ?>) daily.get(0);
            range = range(first);
        }
        List<Column> columns = new ArrayList<>();
        SimpleDateFormat label = new SimpleDateFormat(byDay ? "EEE" : clock24 ? "HH:mm" : "h a", locale);
        long next = now + HOURS_APART * 3600_000L - 1800_000L;
        for (Object row : byDay ? daily : hourly) {
            if (columns.size() == COLUMNS) break;
            if (!(row instanceof Map)) continue;
            Map<?, ?> f = (Map<?, ?>) row;
            Date at = when(f.get("datetime"));
            if (at == null) continue;
            if (!byDay) {
                if (at.getTime() < next) continue;
                next = at.getTime() + HOURS_APART * 3600_000L - 1800_000L;
            }
            String value = byDay ? range(f) : degrees(f.get("temperature"));
            if (value.isEmpty()) continue;
            Object chance = f.get("precipitation_probability");
            int percent = chance instanceof Number ? Math.round(((Number) chance).floatValue()) : 0;
            columns.add(new Column(label.format(at), icon(f.get("condition"), !byDay && dark(at)), value, percent >= 10 ? percent + "%" : ""));
        }
        // Asked about another day, the weather right now would read as that day's.
        boolean headline = !byDay || columns.isEmpty();
        return new Weather(icon(state, dark(new Date(now))), headline ? current : "", headline ? range : "", columns);
    }

    private static String range(Map<?, ?> day) {
        String high = degrees(day.get("temperature")), low = degrees(day.get("templow"));
        return low.isEmpty() || high.isEmpty() ? high : high + " / " + low;
    }

    private static String degrees(Object value) {
        return value instanceof Number ? Math.round(((Number) value).floatValue()) + "°" : "";
    }

    /** Only picks a moon over a sun, so the clock is near enough. */
    private static boolean dark(Date at) {
        Calendar day = Calendar.getInstance();
        day.setTime(at);
        int hour = day.get(Calendar.HOUR_OF_DAY);
        return hour < 6 || hour >= 19;
    }

    static Date when(Object text) {
        if (!(text instanceof String)) return null;
        String plain = ((String) text).replaceFirst("\\.\\d+", "");
        try {
            return new SimpleDateFormat(plain.length() == 19 ? "yyyy-MM-dd'T'HH:mm:ss" : "yyyy-MM-dd'T'HH:mm:ssXXX", Locale.ROOT).parse(plain);
        } catch (ParseException notADate) {
            return null;
        }
    }

    static String icon(Object condition, boolean night) {
        switch (String.valueOf(condition)) {
            case "sunny": return night ? "mdi:weather-night" : "mdi:weather-sunny";
            case "clear-night": return "mdi:weather-night";
            case "partlycloudy": return night ? "mdi:weather-night-partly-cloudy" : "mdi:weather-partly-cloudy";
            case "cloudy": return "mdi:weather-cloudy";
            case "fog": return "mdi:weather-fog";
            case "hail": return "mdi:weather-hail";
            case "lightning": return "mdi:weather-lightning";
            case "lightning-rainy": return "mdi:weather-lightning-rainy";
            case "pouring": return "mdi:weather-pouring";
            case "rainy": return "mdi:weather-rainy";
            case "snowy": return "mdi:weather-snowy";
            case "snowy-rainy": return "mdi:weather-snowy-rainy";
            case "windy": return "mdi:weather-windy";
            case "windy-variant": return "mdi:weather-windy-variant";
            default: return "mdi:weather-cloudy-alert";
        }
    }
}
