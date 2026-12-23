// SPDX-License-Identifier: MIT
package io.github.mjcumming.voicebar;

import android.graphics.Canvas;
import android.graphics.Paint;

/**
 * One look of the bar. To add a look: write a class like {@link LinesStyle}, name it in {@link #named} and add the
 * same name to the Style options in kiosk-satellite-plugin.json. Placement, colors, the card and the text come free.
 */
interface BarStyle {
    /** What a style draws from. The same object is reused for every frame. */
    final class Frame {
        float width;
        float height;
        /** Pixels in one dp. */
        float dp;
        /** The voice, from 0 to 1, already smoothed. 0 while the bar must not follow it. */
        float level;
        /** Runs forward in seconds at the chosen speed. Stands still with Movement on Still. */
        float time;
        boolean thinking;
        int[] colors;
    }

    void draw(Canvas canvas, Paint paint, Frame frame);

    static BarStyle named(String name) {
        return "Solid bar".equals(name) ? new SolidStyle() : new LinesStyle();
    }
}
