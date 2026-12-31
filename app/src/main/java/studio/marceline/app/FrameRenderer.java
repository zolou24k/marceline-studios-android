package studio.marceline.app;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import java.io.File;
import java.io.FileOutputStream;
import java.util.Random;

/** Draws one original 9:16 picture per scene: night sky, moon, hills and a large caption. */
final class FrameRenderer {
    static final int WIDTH = 720, HEIGHT = 1280;
    private static final int[][] SKIES = {
            {0xFF12091F, 0xFF3B1F5C}, {0xFF0B1030, 0xFF2D3270}, {0xFF1B0A17, 0xFF5A1E3E}, {0xFF081A22, 0xFF1F4A55}};

    private FrameRenderer() {}

    static void draw(ScriptPackage script, int index, File out) throws Exception {
        Bitmap bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Random random = new Random(script.title.hashCode() * 31L + index);
        int[] sky = SKIES[Math.floorMod(script.title.hashCode() + index, SKIES.length)];
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setShader(new LinearGradient(0, 0, 0, HEIGHT, sky[0], sky[1], Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, WIDTH, HEIGHT, paint);
        paint.setShader(null);
        paint.setColor(0xCCFFFFFF);
        for (int i = 0; i < 90; i++) canvas.drawCircle(random.nextInt(WIDTH), random.nextInt(HEIGHT * 2 / 3), 1 + random.nextInt(3), paint);
        float moonX = 140 + random.nextInt(440);
        paint.setColor(0x33FFF1C1);
        canvas.drawCircle(moonX, 230, 125, paint);
        paint.setColor(0xFFFFF1C1);
        canvas.drawCircle(moonX, 230, 88, paint);
        paint.setColor(0xFF0A0711);
        canvas.drawOval(-260, 1090, 470, 1520, paint);
        canvas.drawOval(250, 1140, 1000, 1520, paint);

        TextPaint caption = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        caption.setColor(Color.WHITE);
        caption.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        caption.setTextSize(64);
        caption.setShadowLayer(12, 0, 4, 0xCC000000);
        ScriptPackage.Scene scene = script.scenes.get(index);
        text(canvas, scene.caption.isEmpty() ? ScriptPackage.shorten(scene.narration, 60) : scene.caption, caption, 430);
        caption.setTextSize(32);
        caption.setColor(0xFFE2D6FF);
        text(canvas, scene.narration, caption, 850);
        caption.setTextSize(24);
        text(canvas, (index + 1) + " / " + script.scenes.size(), caption, 1210);
        try (FileOutputStream stream = new FileOutputStream(out)) {
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) throw new Exception("Could not save a scene picture.");
        } finally {
            bitmap.recycle();
        }
    }

    private static void text(Canvas canvas, String value, TextPaint paint, int top) {
        StaticLayout layout = StaticLayout.Builder.obtain(value, 0, value.length(), paint, WIDTH - 100)
                .setAlignment(Layout.Alignment.ALIGN_CENTER).setMaxLines(8).build();
        canvas.save();
        canvas.translate(50, top);
        layout.draw(canvas);
        canvas.restore();
    }
}
