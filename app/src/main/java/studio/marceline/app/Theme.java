package studio.marceline.app;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;

/** The vampire-house look: plum night, lavender moonlight, wine and candle glow. */
final class Theme {
    static final int BG = Color.rgb(19, 12, 28), PANEL = Color.rgb(38, 26, 54), PANEL_EDGE = Color.rgb(76, 54, 104),
            TEXT = Color.rgb(247, 240, 252), MUTED = Color.rgb(185, 170, 205), LAVENDER = Color.rgb(190, 150, 255),
            WINE = Color.rgb(150, 32, 72), CRIMSON = Color.rgb(205, 58, 98), CANDLE = Color.rgb(255, 196, 112);

    private Theme() {}

    static int dp(Context c, int value) { return Math.round(value * c.getResources().getDisplayMetrics().density); }

    static Drawable panel(Context c, int fill, int edge) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fill);
        shape.setCornerRadius(dp(c, 18));
        shape.setStroke(dp(c, 1), edge);
        return shape;
    }

    static Drawable pressable(Context c, int fill, int edge) {
        return new RippleDrawable(ColorStateList.valueOf(Color.argb(90, 255, 255, 255)), panel(c, fill, edge), null);
    }
}
