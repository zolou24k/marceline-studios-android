package studio.marceline.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;

/** Original header artwork: a crooked house under the moon, with bats and music notes. */
final class HeroView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    HeroView(Context context) {
        super(context);
        setContentDescription("Marceline Studios. A house under a full moon.");
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension(MeasureSpec.getSize(widthSpec), Theme.dp(getContext(), 190));
    }

    @Override protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight(), u = h / 190f;
        path.reset();
        path.addRoundRect(0, 0, w, h, 24 * u, 24 * u, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(path);
        paint.setShader(new LinearGradient(0, 0, 0, h, 0xff24164a, 0xff5a1f52, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, paint);

        float mx = w - 76 * u, my = 58 * u;
        paint.setShader(new RadialGradient(mx, my, 80 * u, 0x66ffd9a0, 0x00ffd9a0, Shader.TileMode.CLAMP));
        canvas.drawCircle(mx, my, 80 * u, paint);
        paint.setShader(null);
        paint.setColor(0xffffe8c4);
        canvas.drawCircle(mx, my, 34 * u, paint);
        paint.setColor(0x33a06a60);
        canvas.drawCircle(mx - 10 * u, my - 6 * u, 7 * u, paint);
        canvas.drawCircle(mx + 12 * u, my + 12 * u, 5 * u, paint);

        paint.setColor(0xffcfc0f0);
        for (int i = 0; i < 18; i++) canvas.drawCircle((i * 97 % 100) / 100f * w, (i * 53 % 80) * u + 6 * u, (1 + i % 2) * u, paint);

        bat(canvas, mx - 66 * u, 40 * u, 16 * u);
        bat(canvas, mx - 26 * u, 90 * u, 10 * u);
        bat(canvas, mx + 40 * u, 24 * u, 8 * u);

        paint.setColor(0xff1b0f2b);
        path.reset();
        path.moveTo(0, h);
        path.lineTo(0, h - 30 * u);
        path.quadTo(w * .45f, h - 62 * u, w, h - 26 * u);
        path.lineTo(w, h);
        path.close();
        canvas.drawPath(path, paint);

        float x = w - 128 * u, base = h - 34 * u;
        canvas.drawRect(x, base - 48 * u, x + 62 * u, base + 8 * u, paint);
        roof(canvas, x - 8 * u, base - 48 * u, x + 36 * u, base - 92 * u, x + 70 * u, base - 48 * u);
        canvas.drawRect(x + 56 * u, base - 70 * u, x + 80 * u, base + 8 * u, paint);
        roof(canvas, x + 50 * u, base - 70 * u, x + 71 * u, base - 104 * u, x + 86 * u, base - 70 * u);
        paint.setColor(Theme.CANDLE);
        canvas.drawRoundRect(x + 10 * u, base - 36 * u, x + 22 * u, base - 20 * u, 6 * u, 6 * u, paint);
        canvas.drawRoundRect(x + 36 * u, base - 36 * u, x + 48 * u, base - 20 * u, 6 * u, 6 * u, paint);
        canvas.drawCircle(x + 68 * u, base - 52 * u, 5 * u, paint);

        paint.setColor(Theme.LAVENDER);
        note(canvas, 24 * u, h - 24 * u, u);
        note(canvas, 56 * u, h - 40 * u, u * .75f);

        paint.setColor(Theme.TEXT);
        paint.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC));
        paint.setTextSize(34 * u);
        canvas.drawText("Marceline", 20 * u, 56 * u, paint);
        paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        paint.setTextSize(14 * u);
        paint.setColor(Theme.CANDLE);
        paint.setLetterSpacing(.4f);
        canvas.drawText("STUDIOS", 22 * u, 80 * u, paint);
        paint.setLetterSpacing(0);
        canvas.restore();
    }

    private void roof(Canvas canvas, float x1, float y1, float x2, float y2, float x3, float y3) {
        path.reset();
        path.moveTo(x1, y1);
        path.lineTo(x2, y2);
        path.lineTo(x3, y3);
        path.close();
        canvas.drawPath(path, paint);
    }

    private void bat(Canvas canvas, float x, float y, float s) {
        paint.setColor(0xff150b24);
        path.reset();
        path.moveTo(x, y);
        path.quadTo(x - s * .7f, y - s, x - s * 1.6f, y - s * .2f);
        path.quadTo(x - s, y - s * .1f, x - s * .8f, y + s * .4f);
        path.quadTo(x - s * .4f, y, x, y + s * .6f);
        path.quadTo(x + s * .4f, y, x + s * .8f, y + s * .4f);
        path.quadTo(x + s, y - s * .1f, x + s * 1.6f, y - s * .2f);
        path.quadTo(x + s * .7f, y - s, x, y);
        path.close();
        canvas.drawPath(path, paint);
    }

    private void note(Canvas canvas, float x, float y, float u) {
        canvas.drawOval(x - 7 * u, y - 5 * u, x + 5 * u, y + 5 * u, paint);
        canvas.drawRect(x + 2 * u, y - 28 * u, x + 5 * u, y, paint);
        canvas.drawRect(x + 2 * u, y - 28 * u, x + 14 * u, y - 23 * u, paint);
    }
}
