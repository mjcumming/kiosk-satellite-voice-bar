// SPDX-License-Identifier: MIT
package io.github.mjcumming.voicebar;

import java.util.*;
import me.jxl.kiosk.plugins.*;

public final class VoiceBarTest {
    static final class Host implements PluginHost {
        final Set<String> events = new HashSet<>();
        final Map<String, CommandCallback> reads = new HashMap<>();
        OverlaySpec shown;
        int shows, hides;
        public void executeCommand(String c, Map<String, Object> a, CommandCallback cb) { reads.put(c, cb); }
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
