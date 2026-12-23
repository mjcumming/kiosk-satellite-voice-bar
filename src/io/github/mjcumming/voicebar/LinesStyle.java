// SPDX-License-Identifier: MIT
package io.github.mjcumming.voicebar;

import android.graphics.Canvas;
import android.graphics.Paint;

/** Upright lines that rise with the voice, tallest in the middle. */
final class LinesStyle implements BarStyle {
    private static final float LINE = 6, GAP = 5;

    static int count(float width, float dp) { return Math.max(5, (int) ((width / dp + GAP) / (LINE + GAP))); }

    /** How tall line i of n stands, from 0 to 1. */
    static float rise(int i, int n, Frame f) {
        float t = n == 1 ? 0.5f : i / (float) (n - 1);
        if (f.thinking) {
            // One hump travels from end to end and back.
            float at = 0.5f - 0.5f * (float) Math.cos(f.time * 2.2f);
            float away = (t - at) / 0.13f;
            return 0.12f + 0.6f * (float) Math.exp(-away * away);
        }
        float hill = (float) Math.pow(Math.sin(Math.PI * (0.06f + 0.88f * t)), 1.3);
        float ripple = 0.5f + 0.5f * (float) (0.6 * Math.sin(f.time * 7 + i * 1.7) + 0.4 * Math.sin(f.time * 4.3 - i * 0.9));
        // At rest the lines still stand high enough to see from across the room.
        return Math.min(1, hill * (0.28f + 0.17f * ripple + f.level * (0.35f + 0.5f * ripple)));
    }

    @Override public void draw(Canvas canvas, Paint paint, Frame f) {
        int n = count(f.width, f.dp);
        float line = LINE * f.dp, step = n == 1 ? 0 : (f.width - line) / (n - 1), middle = f.height / 2;
        paint.setStyle(Paint.Style.FILL);
        for (int i = 0; i < n; i++) {
            float half = Math.max(Math.min(line, f.height), rise(i, n, f) * f.height) / 2;
            paint.setColor(Options.blend(f.colors, n == 1 ? 0 : i / (float) (n - 1)));
            canvas.drawRoundRect(i * step, middle - half, i * step + line, middle + half, line / 2, line / 2, paint);
        }
    }
}
