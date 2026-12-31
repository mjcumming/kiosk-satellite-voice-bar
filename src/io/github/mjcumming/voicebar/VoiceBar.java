// SPDX-License-Identifier: MIT
package io.github.mjcumming.voicebar;

import android.content.Context;
import android.text.format.DateFormat;
import android.view.View;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Timer;
import java.util.TimerTask;
import me.jxl.kiosk.plugins.KioskPlugin;
import me.jxl.kiosk.plugins.KsTheme;
import me.jxl.kiosk.plugins.OverlayFactory;
import me.jxl.kiosk.plugins.OverlaySpec;
import me.jxl.kiosk.plugins.PluginHost;

/**
 * Follows the voice turn and decides when the bar shows and where. {@link BarView} draws it.
 * Until its skin is picked it follows only that choice, so it costs nothing while another skin draws.
 */
public final class VoiceBar implements KioskPlugin {
    static final String KEY = "voice_bar";
    static final String[] TURN = {"voice.overlay", "voice.state", "voice.level", "voice.text", "voice.appearance"};
    /** The backdrop when Kiosk Satellite's Background is on Skin default, and for Dim the screen. */
    static final float DIM = 0.6f;

    private PluginHost host;
    private int session;
    private Options options = new Options(Collections.<String, Object>emptyMap());
    private boolean selected, selectedHeard, following, appearanceHeard, stateHeard, overlayHeard, textHeard;
    private String overlay = "hidden";
    /** What the overlay on screen was made from, or null while none shows. */
    private String drawn;
    /** The view on screen. Set on the main thread. */
    private volatile BarView view;
    /** What the view draws. Replaced as a whole, so the main thread never sees half a change. */
    private volatile Turn turn = new Turn();
    private volatile float level;
    /** Counts questions, so a forecast that arrives after the next one is dropped. */
    private int asking;
    /** The forecast was tapped away. Nothing shows until the kiosk listens again or a new turn starts. */
    private boolean dismissed;
    /** Runs while the weather card stays on after its turn, or null. */
    private Timer staying;
    /** Whether the kiosk shows 24-hour time. Read when a view is made. */
    private volatile boolean clock24;

    /** The turn as the view needs it. */
    static final class Turn implements Cloneable {
        String state = "idle", command = "", answer = "", theme = "auto";
        Float background;
        float textScale = 1;
        boolean reactive = true;
        /** The turn is over and only its weather card is left. */
        boolean weatherOnly;
        Weather weather;

        Turn copy() {
            try {
                return (Turn) clone();
            } catch (CloneNotSupportedException impossible) {
                throw new AssertionError(impossible);
            }
        }

        boolean thinking() { return "processing".equals(state); }

        String word(Options o) {
            if (!o.stateWord || !answer.isEmpty()) return "";
            // The state is idle during Preview and while an answer lingers.
            return thinking() ? o.thinking : "responding".equals(state) ? o.answering : o.listening;
        }
    }

    @Override public synchronized void start(PluginHost host, Map<String, Object> settings) {
        this.host = host;
        final int current = ++session;
        options = new Options(settings);
        host.subscribe("voice.skin");
        read("getVoiceState", current, data -> {
            if (!selectedHeard) selected = Boolean.TRUE.equals(data.get("skinSelected"));
            if (!overlayHeard) overlay = String.valueOf(data.get("overlay"));
            if (!stateHeard) state(data);
            follow();
            update(false);
        });
    }

    @Override public synchronized void configure(Map<String, Object> settings) {
        options = new Options(settings);
        update(true);
    }

    @Override public void execute(String command, Map<String, Object> arguments) {}

    @Override public synchronized void onEvent(String event, Map<String, Object> payload) {
        if (host == null) return;
        switch (event) {
            case "ks.voice.level":
                Object value = payload.get("level");
                level = value instanceof Number ? ((Number) value).floatValue() : 0;
                redraw(false);
                return;
            case "ks.voice.skin":
                selectedHeard = true;
                selected = Boolean.TRUE.equals(payload.get("selected"));
                follow();
                break;
            case "ks.voice.overlay":
                overlayHeard = true;
                String before = overlay;
                overlay = String.valueOf(payload.get("overlay"));
                // The last question's forecast has no place in a new turn.
                if (!shows(before) && shows(overlay)) {
                    dismissed = false;
                    forgetWeather();
                }
                break;
            case "ks.voice.state":
                stateHeard = true;
                state(payload);
                if ("listening".equals(turn.state) || turn.thinking()) dismissed = false;
                redraw(true);
                break;
            case "ks.voice.text":
                textHeard = true;
                words(payload);
                redraw(true);
                break;
            case "ks.voice.appearance":
                appearanceHeard = true;
                appearance(payload);
                redraw(true);
                break;
            default:
                return;
        }
        update(false);
    }

    @Override public synchronized void stop() {
        host = null;
        stopStaying();
        session++;
        asking++;
        selected = selectedHeard = following = appearanceHeard = stateHeard = overlayHeard = textHeard = false;
        dismissed = false;
        overlay = "hidden";
        drawn = null;
        level = 0;
        turn = new Turn();
    }

    /** For the tests. */
    Turn turn() { return turn; }

    private interface Reader { void read(Map<?, ?> data); }

    private void read(String command, final int current, final Reader reader) {
        host.executeCommand(command, Collections.<String, Object>emptyMap(), (ok, data, error) -> {
            synchronized (VoiceBar.this) {
                if (current == session && host != null && ok && data instanceof Map) reader.read((Map<?, ?>) data);
            }
        });
    }

    private void follow() {
        if (selected == following) return;
        following = selected;
        for (String event : TURN) {
            if (following) host.subscribe(event);
            else host.unsubscribe(event);
        }
        if (!following) {
            appearanceHeard = textHeard = false;
            return;
        }
        read("getVoiceAppearance", session, data -> {
            if (appearanceHeard) return;
            appearance(data);
            redraw(true);
            update(false);
        });
        read("getVoiceText", session, data -> {
            if (textHeard) return;
            words(data);
            redraw(true);
            update(false);
        });
    }

    private void state(Map<?, ?> from) {
        Turn next = turn.copy();
        next.state = String.valueOf(from.get("state"));
        turn = next;
    }

    private void words(Map<?, ?> from) {
        Turn next = turn.copy();
        next.command = from.get("command") instanceof String ? (String) from.get("command") : "";
        next.answer = from.get("answer") instanceof String ? (String) from.get("answer") : "";
        // The words are cleared when the turn ends. The card may stay longer than they do.
        boolean asked = !next.command.isEmpty() && !next.command.equals(turn.command);
        if (asked) next.weather = null;
        turn = next;
        if (asked) askWeather(next.command);
    }

    /** Fetches the forecast as soon as the question is known, so the card is ready with the answer. */
    private void askWeather(final String question) {
        final int current = ++asking;
        final String entity = options.weather;
        if (entity.isEmpty() || !Weather.asked(question, options.weatherWords, options.noCardWords)) return;
        host.executeCommand("getHaEntityState", Collections.<String, Object>singletonMap("entityId", entity), (ok, data, error) -> {
            synchronized (VoiceBar.this) {
                if (current != asking || host == null || !ok || !(data instanceof Map)) return;
                final Map<?, ?> state = (Map<?, ?>) data;
                forecast(entity, "daily", current, daily -> {
                    show(state, daily, Collections.emptyList(), question);
                    if (!Weather.days(question)) forecast(entity, "hourly", current, hourly -> show(state, daily, hourly, question));
                });
            }
        });
    }

    private interface Forecast { void read(List<?> rows); }

    private void forecast(String entity, String type, final int current, final Forecast reader) {
        Map<String, Object> message = new HashMap<>();
        message.put("type", "call_service");
        message.put("domain", "weather");
        message.put("service", "get_forecasts");
        message.put("service_data", Collections.singletonMap("type", type));
        message.put("target", Collections.singletonMap("entity_id", entity));
        message.put("return_response", true);
        try {
            host.haCall(message, (ok, data, error) -> {
                synchronized (VoiceBar.this) {
                    if (current != asking || host == null) return;
                    if (!ok) host.log("No " + type + " forecast: " + error);
                    reader.read(rows(ok ? data : null, entity));
                }
            });
        } catch (UnsupportedOperationException | LinkageError olderHost) {
            reader.read(Collections.emptyList());
        }
    }

    /** The rows in a get_forecasts result: {response: {entity: {forecast: [...]}}}. */
    static List<?> rows(Object data, String entity) {
        for (String key : new String[] {"response", entity, "forecast"}) data = data instanceof Map ? ((Map<?, ?>) data).get(key) : null;
        return data instanceof List ? (List<?>) data : Collections.emptyList();
    }

    private void show(Map<?, ?> state, List<?> daily, List<?> hourly, String question) {
        Turn next = turn.copy();
        next.weather = Weather.of(state, daily, hourly, Weather.days(question), clock24, Locale.getDefault(), System.currentTimeMillis());
        turn = next;
        redraw(true);
        update(false);
    }

    private void appearance(Map<?, ?> from) {
        Turn next = turn.copy();
        next.theme = from.get("theme") instanceof String ? (String) from.get("theme") : "auto";
        next.background = from.get("background") instanceof Number ? ((Number) from.get("background")).floatValue() : null;
        next.textScale = from.get("textScale") instanceof Number ? ((Number) from.get("textScale")).floatValue() : 1;
        next.reactive = !Boolean.FALSE.equals(from.get("reactive"));
        turn = next;
    }

    private void redraw(boolean words) {
        BarView now = view;
        if (now == null) return;
        if (words) now.post(now::refresh);
        else now.postInvalidate();
    }

    /** How dark the screen behind the bar gets, from 0 to 1. */
    private float backdrop() {
        if ("full".equals(overlay)) return turn.background != null ? turn.background : DIM;
        return "Dim the screen".equals(options.behind) ? DIM : 0;
    }

    private static boolean shows(String overlay) { return "full".equals(overlay) || "docked".equals(overlay); }

    private void forgetWeather() {
        asking++;
        stopStaying();
        Turn next = turn.copy();
        next.weather = null;
        next.command = "";
        next.weatherOnly = false;
        turn = next;
    }

    /** Leaves the weather card on screen by itself, where a tap closes it. */
    private void stay() {
        Turn next = turn.copy();
        next.weatherOnly = true;
        turn = next;
        final Timer timer = staying = new Timer("voice-bar-weather", true);
        timer.schedule(new TimerTask() {
            @Override public void run() {
                synchronized (VoiceBar.this) {
                    if (staying == timer) closeWeather();
                }
            }
        }, options.weatherSeconds * 1000L);
        drawn = "weather";
        host.showOverlay(KEY, spec(options, false, 0, false).touchable(true), new Factory(options, 0));
    }

    private void stopStaying() {
        if (staying != null) staying.cancel();
        staying = null;
    }

    /** Whether the forecast shows with its answer, where a tap closes it. */
    private boolean tappable() { return turn.weather != null && !turn.answer.isEmpty(); }

    /** Closes the forecast. During the turn, the user's action can end the turn as well. */
    synchronized void tapped() {
        if (host == null) return;
        if (staying != null) {
            closeWeather();
            return;
        }
        if (dismissed || !tappable()) return;
        dismissed = true;
        asking++;
        Turn next = turn.copy();
        next.weather = null;
        turn = next;
        update(false);
        try {
            host.runAction("tapAction", (ok, data, error) -> {});
        } catch (RuntimeException | LinkageError unavailable) {
            // The forecast is closed either way.
        }
    }

    /** Closes a card that stayed after its turn. */
    synchronized void closeWeather() {
        if (staying == null || host == null) return;
        forgetWeather();
        update(false);
    }

    /** Shows, replaces or hides the overlay so it matches what is wanted. */
    private void update(boolean rebuild) {
        if (host == null) return;
        boolean show = selected && shows(overlay) && !dismissed;
        if (!show) {
            if (selected && !rebuild) {
                if (staying != null) return;
                if (drawn != null && turn.weather != null && options.weatherSeconds > 0) {
                    stay();
                    return;
                }
            }
            if (staying != null) forgetWeather();
            if (drawn != null) host.hideOverlay(KEY);
            drawn = null;
            level = 0;
            return;
        }
        float dim = backdrop();
        boolean tap = tappable();
        String want = overlay + " " + dim + (tap ? " tap" : "");
        if (want.equals(drawn) && !rebuild) return;
        boolean fresh = drawn == null;
        drawn = want;
        host.showOverlay(KEY, spec(options, "full".equals(overlay), dim, fresh).touchable(tap), new Factory(options, dim));
    }

    static OverlaySpec spec(Options o, boolean full, float dim, boolean fresh) {
        OverlaySpec spec;
        if (full || dim > 0) {
            spec = OverlaySpec.fullScreen();
            try {
                spec.opaque(dim >= 1);
            } catch (LinkageError olderHost) {
                // Kiosk Satellite 2026.12.26 and earlier draw the dashboard under the bar.
            }
        } else if ("Top".equals(o.position)) {
            spec = OverlaySpec.at(OverlaySpec.TOP).inset(0, o.edge, 0, 0);
        } else if ("Bottom".equals(o.position)) {
            spec = OverlaySpec.at(OverlaySpec.BOTTOM).inset(0, 0, 0, o.edge);
        } else {
            spec = OverlaySpec.at(OverlaySpec.CENTER);
        }
        return spec.onTop(true).touchable(false).closeOnBack(false)
                .enter(fresh ? OverlaySpec.FADE : OverlaySpec.NONE).exit(OverlaySpec.FADE).transitionDuration(150);
    }

    private final class Factory implements OverlayFactory {
        private final Options made;
        private final float dim;

        Factory(Options made, float dim) { this.made = made; this.dim = dim; }

        @Override public View create(Context context, KsTheme theme) {
            BarView next = new BarView(context, theme, made, dim, () -> turn, () -> level);
            view = next;
            next.setOnClickListener(view -> tapped());
            clock24 = DateFormat.is24HourFormat(context);
            return next;
        }

        @Override public void onThemeChanged(View shown, KsTheme theme) { ((BarView) shown).retheme(theme); }

        @Override public void onDestroy(View gone) { if (view == gone) view = null; }
    }
}
