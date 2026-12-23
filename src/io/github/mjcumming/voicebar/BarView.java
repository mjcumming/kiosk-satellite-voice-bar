// SPDX-License-Identifier: MIT
package io.github.mjcumming.voicebar;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import me.jxl.kiosk.plugins.KsTheme;

/** The bar, its card and the words under it. Lives on the main thread. */
final class BarView extends FrameLayout {
    interface Source<T> { T get(); }

    private final Options options;
    private final float dim;
    private final Source<VoiceBar.Turn> turn;
    private final Source<Float> level;
    private final LinearLayout column;
    private final Bar bar;
    private final TextView word, said, answer;
    private KsTheme theme;

    BarView(Context context, KsTheme theme, Options options, float dim, Source<VoiceBar.Turn> turn, Source<Float> level) {
        super(context);
        this.theme = theme;
        this.options = options;
        this.dim = dim;
        this.turn = turn;
        this.level = level;
        int screen = context.getResources().getDisplayMetrics().widthPixels;
        boolean card = "Card".equals(options.behind);
        int side = theme.px(card ? 28 : 0);
        // A narrow setting on a small screen still leaves room for the words.
        int width = Math.min(screen - 2 * side, Math.max(Math.round(screen * options.width) - 2 * side, theme.px(160)));

        column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.CENTER_HORIZONTAL);
        column.setPadding(side, theme.px(card ? 24 : 0), side, theme.px(card ? 20 : 0));
        bar = new Bar(context);
        column.addView(bar, new LinearLayout.LayoutParams(width, theme.px(options.thickness)));
        word = line(1, width, 12);
        said = line(2, width, 12);
        answer = line("Middle".equals(options.position) ? 8 : 4, width, 6);

        boolean top = "Top".equals(options.position), bottom = "Bottom".equals(options.position), fills = dim > 0;
        LayoutParams place = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL | (top ? Gravity.TOP : bottom ? Gravity.BOTTOM : Gravity.CENTER_VERTICAL));
        if (fills && top) place.topMargin = theme.px(options.edge);
        if (fills && bottom) place.bottomMargin = theme.px(options.edge);
        addView(column, place);
        refresh();
    }

    private TextView line(int lines, int width, int above) {
        TextView text = new TextView(getContext());
        text.setGravity(Gravity.CENTER);
        text.setMaxLines(lines);
        text.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams place = new LinearLayout.LayoutParams(width, LinearLayout.LayoutParams.WRAP_CONTENT);
        place.topMargin = theme.px(above);
        column.addView(text, place);
        return text;
    }

    void retheme(KsTheme next) {
        theme = next;
        refresh();
    }

    /** Colors, sizes and words again, from the settings and the turn as they are now. */
    void refresh() {
        VoiceBar.Turn now = turn.get();
        boolean dark = "dark".equals(now.theme) || !"light".equals(now.theme) && theme.isDark();
        boolean own = options.ownColors();
        int ink = own ? options.text : dark || dim >= 0.5f && !"Card".equals(options.behind) ? 0xFFE8EAED : 0xFF212327;
        int back = own ? options.card : dark ? 0xFF2A2B2F : 0xFFFFFFFF;
        setBackgroundColor(Color.argb(Math.round(255 * dim), 0, 0, 0));
        if ("Card".equals(options.behind)) {
            GradientDrawable card = new GradientDrawable();
            card.setColor(back);
            card.setCornerRadius(theme.px(theme.radiusCard()));
            card.setStroke(Math.max(1, theme.px(1)), ink & 0xFFFFFF | 0x55000000);
            column.setBackground(card);
        }
        show(word, now.word(options), 22 * now.textScale, 600, ink);
        show(said, now.command, 18 * now.textScale, 400, ink & 0xFFFFFF | 0xBF000000);
        show(answer, now.answer.isEmpty() ? now.tool : now.answer, 24 * now.textScale, 500, ink);
        bar.frame.colors = own ? options.bar : "Kiosk theme".equals(options.colors)
                ? new int[] {theme.color("primary"), theme.color("tertiary")} : Options.ORIGINAL;
        bar.invalidate();
    }

    private void show(TextView view, String text, float size, int weight, int color) {
        theme.styleText(view, size, weight, "onSurface");
        view.setTextColor(color);
        view.setText(text);
        view.setVisibility(text.isEmpty() ? GONE : VISIBLE);
    }

    @Override public void invalidate() {
        super.invalidate();
        // The level arrives through postInvalidate on this view. The bar is what has to draw it.
        if (bar != null) bar.invalidate();
    }

    private final class Bar extends View {
        final BarStyle.Frame frame = new BarStyle.Frame();
        private final BarStyle style = BarStyle.named(options.style);
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private long last;

        Bar(Context context) {
            super(context);
            frame.colors = Options.ORIGINAL;
        }

        @Override protected void onDraw(Canvas canvas) {
            VoiceBar.Turn now = turn.get();
            long clock = SystemClock.uptimeMillis();
            float passed = last == 0 ? 0 : Math.min(0.1f, (clock - last) / 1000f);
            last = clock;
            float target = now.reactive ? level.get() : 0;
            frame.level += (target - frame.level) * Math.min(1, passed * 14);
            frame.time += passed * options.speed;
            frame.width = getWidth();
            frame.height = getHeight();
            frame.dp = getResources().getDisplayMetrics().density;
            frame.thinking = now.thinking();
            if (frame.width > 0 && frame.height > 0) style.draw(canvas, paint, frame);
            // Still, the bar rests once it has caught up with the voice.
            if (options.speed > 0 || Math.abs(target - frame.level) > 0.01f) postInvalidateOnAnimation();
            else last = 0;
        }
    }
}
