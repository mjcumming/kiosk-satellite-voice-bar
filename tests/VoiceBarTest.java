// SPDX-License-Identifier: MIT
package io.github.mjcumming.voicebar;

import java.util.*;
import me.jxl.kiosk.plugins.*;

public final class VoiceBarTest {
    static final class Host implements PluginHost {
        final Set<String> events = new HashSet<>();
        final Map<String, CommandCallback> forecasts = new HashMap<>();
        public void haCall(Map<String, Object> m, CommandCallback cb) { forecasts.put((String) ((Map<?, ?>) m.get("service_data")).get("type"), cb); }
        final Map<String, CommandCallback> reads = new HashMap<>();
        OverlaySpec shown;
        int shows, hides;
        public void executeCommand(String c, Map<String, Object> a, CommandCallback cb) { reads.put(c, cb); }
        final List<String> actions = new ArrayList<>();
        public void runAction(String s, CommandCallback cb) { actions.add(s); cb.onResult(false, null, "No action is chosen"); }
        public void subscribe(String e) { events.add(e); }
        public void unsubscribe(String e) { events.remove(e); }
        public void showOverlay(String k, OverlaySpec s, OverlayFactory f) { assert k.matches("[a-z][a-z0-9_]{0,39}"); shown = s; shows++; }
        public void hideOverlay(String k) { shown = null; hides++; }
        public void showWindow(String a, String b, String c) {}
        public void hideWindow() {}
        public void log(String m) {}
        public void status(String m, boolean e) {}
    }

    static Map<String, Object> map(Object... p) {
        Map<String, Object> m = new HashMap<>();
        for (int i = 0; i < p.length; i += 2) m.put((String) p[i], p[i + 1]);
        return m;
    }

    static Host picked(VoiceBar bar, Map<String, Object> settings) {
        Host host = new Host();
        bar.start(host, settings);
        bar.onEvent("ks.voice.skin", map("selected", true));
        return host;
    }

    public static void main(String[] args) {
        turns();
        places();
        settings();
        looks();
        weather();
        staying();
        tapping();
        System.out.println("Voice Bar: all checks passed");
    }

    static void turns() {
        VoiceBar bar = new VoiceBar();
        Host host = new Host();
        bar.start(host, map());
        assert host.events.equals(Collections.singleton("voice.skin")) : "another skin draws, so it follows only the choice";
        host.reads.get("getVoiceState").onResult(true, map("state", "idle", "skinSelected", false, "overlay", "docked"), null);
        assert host.shown == null;
        bar.onEvent("ks.voice.skin", map("selected", true));
        assert host.events.containsAll(Arrays.asList(VoiceBar.TURN)) && host.shown != null;
        assert host.shown.onTop() && !host.shown.touchable() && !host.shown.closeOnBack();
        int shows = host.shows;
        bar.onEvent("ks.voice.level", map("level", 0.7));
        bar.onEvent("ks.voice.state", map("state", "processing"));
        bar.onEvent("ks.voice.text", map("command", "hi", "answer", "", "tools", Collections.emptyList()));
        assert host.shows == shows : "a change during the turn never builds a new overlay";
        bar.onEvent("ks.voice.overlay", map("overlay", "hidden"));
        assert host.shown == null;
        bar.onEvent("ks.voice.overlay", map("overlay", "docked"));
        bar.onEvent("ks.voice.skin", map("selected", false));
        assert host.shown == null && host.events.equals(Collections.singleton("voice.skin"));
        PluginHost.CommandCallback late = host.reads.get("getVoiceState");
        bar.stop();
        late.onResult(true, map("skinSelected", true, "overlay", "docked", "state", "idle"), null);
        bar.onEvent("ks.voice.overlay", map("overlay", "docked"));
        assert host.shown == null : "nothing shows after stop";
        // A restart follows the skin choice again.
        Host again = picked(bar, map());
        bar.onEvent("ks.voice.overlay", map("overlay", "docked"));
        assert again.shown != null;
    }

    static void places() {
        VoiceBar bar = new VoiceBar();
        Host host = picked(bar, map());
        bar.onEvent("ks.voice.overlay", map("overlay", "docked"));
        assert OverlaySpec.CENTER.equals(host.shown.anchor()) && host.shown.width() == OverlaySpec.WRAP;
        bar.configure(map("position", "Top", "edge", 20));
        assert OverlaySpec.TOP.equals(host.shown.anchor()) && host.shown.insetTop() == 20 && host.shown.insetBottom() == 0;
        assert OverlaySpec.NONE.equals(host.shown.enter()) : "a settings change swaps in place";
        bar.configure(map("position", "Bottom", "edge", 30.0));
        assert OverlaySpec.BOTTOM.equals(host.shown.anchor()) && host.shown.insetBottom() == 30;
        bar.configure(map("behind", "Dim the screen"));
        assert host.shown.width() == OverlaySpec.FILL && !host.shown.opaque();
        bar.onEvent("ks.voice.overlay", map("overlay", "full"));
        bar.onEvent("ks.voice.appearance", map("theme", "dark", "background", 1.0, "textScale", 1.0, "reactive", true));
        assert host.shown.opaque() && host.shown.width() == OverlaySpec.FILL;
    }

    static void settings() {
        Options o = new Options(map());
        assert o.style.equals("Voice lines") && o.width == 0.5f && o.thickness == 72 && o.stateWord && o.speed == 1;
        o = new Options(map("width", 500, "thickness", -4, "card", "red", "bar", Collections.emptyList(), "speed", "Still"));
        assert o.width == 1 && o.thickness == 6 && o.card == 0xFF1A2133 && o.bar.length == 2 && o.speed == 0;
        o = new Options(map("bar", Arrays.asList(map("color", "#000000"), map("color", "#FFFFFF"))));
        assert Options.blend(o.bar, 0) == 0xFF000000 && Options.blend(o.bar, 1) == 0xFFFFFFFF && Options.blend(o.bar, 0.5f) == 0xFF808080;
        assert Options.blend(new int[] {0xFF123456}, 0.3f) == 0xFF123456;
        VoiceBar.Turn t = new VoiceBar.Turn();
        assert t.word(o).equals("Listening");
        t.state = "processing";
        assert t.word(o).equals("Thinking") && t.word(new Options(map("thinking", "Momento"))).equals("Momento");
        t.state = "responding";
        assert t.word(o).equals("Answering");
        t.answer = "Yes";
        assert t.word(o).isEmpty() && new VoiceBar.Turn().word(new Options(map("stateWord", false))).isEmpty();
    }

    static void weather() {
        List<String> words = new Options(map()).weatherWords, places = Options.phrases("Cabin, minaki");
        for (String yes : new String[] {"So what's the weather today?", "What's the weather?", "Will it rain tomorrow?", "what's the forecast for the weekend",
                "What's the weather in the morning?", "Is it going to snow in the next 3 hours", "Is it cold outside?"})
            assert Weather.asked(yes, words, places) : yes;
        for (String no : new String[] {"What time is it?", "What's the weather at the cabin?", "what's the cabin weather", "What's the weather in Chicago?",
                "Play Purple Rain", "Turn on the outside lights", "What's the temperature in the kitchen?", ""})
            assert !Weather.asked(no, words, places) : no;
        assert Weather.days("What's the weather tomorrow?") && Weather.days("forecast for Friday") && Weather.days("this week");
        assert !Weather.days("What's the weather today?") && !Weather.days("What's the weather?");

        TimeZone.setDefault(TimeZone.getTimeZone("America/Chicago"));
        long now = Weather.when("2026-12-23T15:00:00+00:00").getTime();
        Map<String, Object> state = map("status", "available", "state", "snowy", "attributes", map("temperature", 25.4));
        List<Object> daily = new ArrayList<>(), hourly = new ArrayList<>();
        for (int i = 0; i < 7; i++) daily.add(map("datetime", "2026-12-" + (23 + i) + "T18:00:00+00:00", "condition", "sunny", "temperature", 29, "templow", -4.6, "precipitation_probability", 40));
        for (int i = 0; i < 9; i++) hourly.add(map("datetime", "2026-12-23T" + (15 + i) + ":00:00+00:00", "condition", "sunny", "temperature", 20 + i));
        Weather w = Weather.of(state, daily, hourly, false, false, Locale.US, now);
        assert w.now.equals("25°") && w.range.equals("29° / -5°") && w.icon.equals("mdi:weather-snowy") : w.now + w.range;
        assert w.columns.size() == 2 && w.columns.get(0).label.equals("12 PM") && w.columns.get(1).label.equals("3 PM") && w.columns.get(0).note.isEmpty();
        w = Weather.of(state, daily, hourly, true, false, Locale.US, now);
        assert w.now.isEmpty() && w.columns.size() == 5 && w.columns.get(0).label.equals("Wed") && w.columns.get(0).note.equals("40%") && w.columns.get(0).icon.equals("mdi:weather-sunny");
        assert Weather.of(map("status", "unavailable"), daily, hourly, true, false, Locale.US, now) == null;

        VoiceBar bar = new VoiceBar();
        Host host = picked(bar, map("weather", "weather.home"));
        bar.onEvent("ks.voice.text", map("command", "What time is it?", "answer", ""));
        assert !host.reads.containsKey("getHaEntityState");
        bar.onEvent("ks.voice.text", map("command", "What's the weather?", "answer", ""));
        host.reads.get("getHaEntityState").onResult(true, state, null);
        PluginHost.CommandCallback late = host.forecasts.get("daily");
        late.onResult(true, map("response", map("weather.home", map("forecast", daily))), null);
        assert bar.turn().weather != null && host.forecasts.containsKey("hourly");
        bar.onEvent("ks.voice.text", map("command", "What's the weather?", "answer", "Snowy", "tools", Arrays.asList("Trigger sentence")));
        assert bar.turn().weather != null : "the answer keeps the card";
        bar.onEvent("ks.voice.text", map("command", "What time is it?", "answer", ""));
        assert bar.turn().weather == null;
        late.onResult(true, map("response", map("weather.home", map("forecast", daily))), null);
        assert bar.turn().weather == null : "a late forecast never lands on the next question";
        assert BarView.size("8:48 AM") > BarView.size("It's snowy and 26°F right now.") && VoiceBar.rows(null, "weather.home").isEmpty();
    }

    /** After its turn the weather card stays by itself until its time is up, a tap or the next turn. */
    static void staying() {
        VoiceBar bar = new VoiceBar();
        Host host = picked(bar, map("weather", "weather.home", "weatherSeconds", 60, "behind", "Dim the screen"));
        askedWeather(bar, host);
        bar.onEvent("ks.voice.text", map("command", "", "answer", ""));
        bar.onEvent("ks.voice.overlay", map("overlay", "hidden"));
        assert host.shown != null && host.shown.touchable() && host.shown.width() == OverlaySpec.WRAP;
        assert bar.turn().weatherOnly && bar.turn().weather != null : "the words are gone, the forecast stays";
        int shows = host.shows;
        bar.onEvent("ks.voice.overlay", map("overlay", "hidden"));
        assert host.shown != null && host.shows == shows;
        bar.closeWeather();
        assert host.shown == null && bar.turn().weather == null && !bar.turn().weatherOnly;

        askedWeather(bar, host);
        bar.onEvent("ks.voice.overlay", map("overlay", "hidden"));
        bar.onEvent("ks.voice.overlay", map("overlay", "docked"));
        assert host.shown != null && !host.shown.touchable() && bar.turn().weather == null && !bar.turn().weatherOnly : "a new turn starts clean";
        bar.onEvent("ks.voice.overlay", map("overlay", "hidden"));
        assert host.shown == null : "without a forecast nothing stays";

        askedWeather(bar, host);
        bar.onEvent("ks.voice.overlay", map("overlay", "hidden"));
        bar.onEvent("ks.voice.skin", map("selected", false));
        assert host.shown == null : "another skin takes the card away";
        bar.onEvent("ks.voice.skin", map("selected", true));

        bar.configure(map("weather", "weather.home", "weatherSeconds", 1));
        askedWeather(bar, host);
        bar.onEvent("ks.voice.overlay", map("overlay", "hidden"));
        assert host.shown != null;
        try { Thread.sleep(1500); } catch (InterruptedException stop) { throw new AssertionError(stop); }
        synchronized (bar) { assert host.shown == null : "its time is up"; }

        bar.configure(map("weather", "weather.home"));
        askedWeather(bar, host);
        bar.onEvent("ks.voice.overlay", map("overlay", "hidden"));
        assert host.shown == null : "0 closes it with the answer";
        askedWeather(bar, host);
        bar.stop();
        assert bar.turn().weather == null;
    }

    /** A tap closes the forecast during its turn too, and runs the chosen action once. */
    static void tapping() {
        VoiceBar bar = new VoiceBar();
        Host host = picked(bar, map("weather", "weather.home", "weatherSeconds", 60));
        bar.onEvent("ks.voice.overlay", map("overlay", "docked"));
        bar.onEvent("ks.voice.text", map("command", "What time is it?", "answer", "8:48 AM"));
        bar.tapped();
        assert host.shown != null && !host.shown.touchable() && host.actions.isEmpty() : "other answers let touches through";
        bar.onEvent("ks.voice.overlay", map("overlay", "hidden"));

        askedWeather(bar, host);
        assert host.shown.touchable() : "a tap works as soon as the answer is there";
        bar.onEvent("ks.voice.state", map("state", "responding"));
        bar.tapped();
        bar.tapped();
        assert host.shown == null && host.actions.equals(Collections.singletonList("tapAction"));
        bar.onEvent("ks.voice.state", map("state", "idle"));
        bar.onEvent("ks.voice.text", map("command", "What's the weather?", "answer", "It's 27 now."));
        bar.onEvent("ks.voice.appearance", map("theme", "dark"));
        assert host.shown == null && bar.turn().weather == null : "it stays away for the rest of the turn";
        bar.onEvent("ks.voice.overlay", map("overlay", "hidden"));
        assert host.shown == null : "a closed forecast is not kept";

        askedWeather(bar, host);
        bar.tapped();
        bar.onEvent("ks.voice.text", map("command", "", "answer", ""));
        bar.onEvent("ks.voice.state", map("state", "listening"));
        assert host.shown != null && !host.shown.touchable() : "listening is never hidden";
        bar.onEvent("ks.voice.overlay", map("overlay", "hidden"));

        askedWeather(bar, host);
        bar.onEvent("ks.voice.overlay", map("overlay", "hidden"));
        bar.tapped();
        assert host.shown == null && host.actions.size() == 2 : "after the turn there is nothing to end";
    }

    private static void askedWeather(VoiceBar bar, Host host) {
        bar.onEvent("ks.voice.overlay", map("overlay", "docked"));
        bar.onEvent("ks.voice.text", map("command", "What's the weather?", "answer", ""));
        host.reads.get("getHaEntityState").onResult(true, map("status", "available", "state", "fog", "attributes", map("temperature", 27)), null);
        host.forecasts.get("daily").onResult(true, map("response", map("weather.home", map("forecast", Collections.emptyList()))), null);
        assert bar.turn().weather != null && host.shown != null && !host.shown.touchable();
        bar.onEvent("ks.voice.text", map("command", "What's the weather?", "answer", "It's 27 now."));
    }

    /** Every look keeps inside its space, and a loud voice always stands taller than silence. */
    static void looks() {
        BarStyle.Frame f = new BarStyle.Frame();
        for (int n : new int[] {5, 24, 90}) for (int k = 0; k < 600; k++) {
            f.time = k / 30f;
            float quiet = 0, loud = 0;
            for (int i = 0; i < n; i++) {
                f.thinking = false;
                f.level = 0; float a = LinesStyle.rise(i, n, f);
                f.level = 1; float b = LinesStyle.rise(i, n, f);
                f.thinking = true; float c = LinesStyle.rise(i, n, f);
                assert a >= 0 && b <= 1 && c >= 0 && c <= 1 : a + " " + b + " " + c;
                quiet = Math.max(quiet, a); loud = Math.max(loud, b);
            }
            assert loud > quiet;
            f.thinking = false;
            f.level = 0; float rest = SolidStyle.thickness(f);
            f.level = 1; assert SolidStyle.thickness(f) > rest && SolidStyle.thickness(f) <= 1;
        }
        assert LinesStyle.count(640, 1) == 58 && LinesStyle.count(10, 2) == 5;
        assert BarStyle.named("Solid bar") instanceof SolidStyle && BarStyle.named("Voice lines") instanceof LinesStyle;
    }
}
