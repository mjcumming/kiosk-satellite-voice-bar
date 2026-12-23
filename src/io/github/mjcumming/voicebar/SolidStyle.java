// SPDX-License-Identifier: MIT
package io.github.mjcumming.voicebar;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;

/** One rounded bar that thickens with the voice. A light band crosses it while the assistant thinks. */
final class SolidStyle implements BarStyle {
    private LinearGradient fill;
    private float fillWidth;
    private int[] fillColors;

    /** The bar's height as a share of the space it has, from 0 to 1. */
    static float thickness(Frame f) {
        float breath = 0.5f - 0.5f * (float) Math.cos(f.time * 2.1f);
        return Math.min(1, f.thinking ? 0.4f : 0.4f + 0.08f * breath + 0.52f * f.level);
    }

    @Override public void draw(Canvas canvas, Paint paint, Frame f) {
        if (fill == null || fillWidth != f.width || fillColors != f.colors) {
            int[] two = f.colors.length > 1 ? f.colors : new int[] {f.colors[0], f.colors[0]};
            fill = new LinearGradient(0, 0, f.width, 0, two, null, Shader.TileMode.CLAMP);
            fillWidth = f.width;
            fillColors = f.colors;
        }
        float half = Math.max(3 * f.dp, thickness(f) * f.height / 2), middle = f.height / 2;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF000000);
        paint.setShader(fill);
        canvas.drawRoundRect(0, middle - half, f.width, middle + half, half, half, paint);
        paint.setShader(null);
        if (f.thinking) {
            float band = f.width * 0.22f, at = (0.5f - 0.5f * (float) Math.cos(f.time * 2.2f)) * (f.width - band);
            paint.setColor(0x99FFFFFF);
            canvas.drawRoundRect(at, middle - half, at + band, middle + half, half, half, paint);
        }
    }
}
