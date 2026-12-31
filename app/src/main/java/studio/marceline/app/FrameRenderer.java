package studio.marceline.app;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import java.io.File;
import java.io.FileOutputStream;
import java.util.Random;

/** Draws two layers per scene: a background that the camera moves over, and still captions on top. */
final class FrameRenderer {
    static final int WIDTH = 720, HEIGHT = 1280;
    private static final int[][] SKIES = {
            {0xFF12091F, 0xFF3B1F5C}, {0xFF0B1030, 0xFF2D3270}, {0xFF1B0A17, 0xFF5A1E3E}, {0xFF081A22, 0xFF1F4A55}};

    private FrameRenderer() {}

    static void background(ScriptPackage script, int index, File out) throws Exception {
        Bitmap bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bitmap);
        Random random = new Random(script.title.hashCode() * 31L + index);
        ScriptPackage.Scene scene = script.scenes.get(index);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        switch (Scenery.pick(scene.caption + " " + scene.narration, script.title + " " + script.joined(), index)) {
            case SEWER: sewer(c, p, random); break;
            case VENTS: vents(c, p, random); break;
            case FOREST: forest(c, p, random); break;
            case CITY: city(c, p, random); break;
            case OCEAN: ocean(c, p, random); break;
            case SPACE: space(c, p, random); break;
            default:
                int[] colors = SKIES[Math.floorMod(script.title.hashCode() + index, SKIES.length)];
                night(c, p, random, colors[0], colors[1]);
        }
        try (FileOutputStream stream = new FileOutputStream(out)) {
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) throw new Exception("Could not save a scene picture.");
        } finally {
            bitmap.recycle();
        }
    }

    private static void gradient(Canvas c, Paint p, int top, int bottom) {
        p.setShader(new LinearGradient(0, 0, 0, HEIGHT, top, bottom, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, WIDTH, HEIGHT, p);
        p.setShader(null);
    }

    private static void dots(Canvas c, Paint p, Random r, int color, int count, int maxY, int size) {
        p.setColor(color);
        for (int i = 0; i < count; i++) c.drawCircle(r.nextInt(WIDTH), r.nextInt(maxY), 1 + r.nextInt(size), p);
    }

    private static void night(Canvas c, Paint p, Random r, int top, int bottom) {
        gradient(c, p, top, bottom);
        dots(c, p, r, 0xCCFFFFFF, 90, HEIGHT * 2 / 3, 3);
        float moon = 140 + r.nextInt(440);
        p.setColor(0x33FFF1C1);
        c.drawCircle(moon, 230, 125, p);
        p.setColor(0xFFFFF1C1);
        c.drawCircle(moon, 230, 88, p);
        p.setColor(0xFF0A0711);
        c.drawOval(-260, 1090, 470, 1520, p);
        c.drawOval(250, 1140, 1000, 1520, p);
    }

    /** A brick tunnel with a round mouth and green water. */
    private static void sewer(Canvas c, Paint p, Random r) {
        gradient(c, p, 0xFF15201A, 0xFF24352A);
        for (int y = 0, row = 0; y < 900; y += 54, row++)
            for (int x = row % 2 == 0 ? 0 : -60; x < WIDTH; x += 120) {
                p.setColor(r.nextBoolean() ? 0xFF34453A : 0xFF2C3B33);
                c.drawRoundRect(x + 4, y + 4, x + 116, y + 50, 8, 8, p);
            }
        p.setColor(0xFF5A6B5E);
        c.drawCircle(360, 620, 310, p);
        p.setColor(0xFF07100C);
        c.drawCircle(360, 620, 260, p);
        c.drawRect(100, 620, 620, 900, p);
        gradientWater(c, p, 900, 0xFF4F8F3A, 0xFF16301B);
        dots(c, p, r, 0x668CFF66, 40, HEIGHT, 9);
    }

    private static void gradientWater(Canvas c, Paint p, int from, int top, int bottom) {
        p.setShader(new LinearGradient(0, from, 0, HEIGHT, top, bottom, Shader.TileMode.CLAMP));
        c.drawRect(0, from, WIDTH, HEIGHT, p);
        p.setShader(null);
        p.setColor(0x33FFFFFF);
        for (int y = from + 30; y < HEIGHT; y += 60)
            for (int x = (y / 60) % 2 * 70; x < WIDTH; x += 190) c.drawRoundRect(x, y, x + 90, y + 7, 4, 4, p);
    }

    /** Looking down a metal air duct. */
    private static void vents(Canvas c, Paint p, Random r) {
        gradient(c, p, 0xFF20242C, 0xFF12141A);
        for (int i = 0; i < 8; i++) {
            float inset = i * 42;
            int shade = 150 - i * 15;
            p.setColor(0xFF000000 | (shade << 16) | ((shade + 6) << 8) | (shade + 16));
            c.drawRoundRect(inset, 140 + inset * 1.4f, WIDTH - inset, 1140 - inset * 1.4f, 30, 30, p);
        }
        p.setColor(0xFF05060A);
        c.drawRect(320, 560, 400, 720, p);
        p.setColor(0xFF2A2E38);
        for (int y = 30; y < 130; y += 30) c.drawRoundRect(60, y, 660, y + 14, 7, 7, p);
        for (int y = 1170; y < 1260; y += 30) c.drawRoundRect(60, y, 660, y + 14, 7, 7, p);
        dots(c, p, r, 0x55FFD9A0, 25, HEIGHT, 4);
    }

    private static void forest(Canvas c, Paint p, Random r) {
        night(c, p, r, 0xFF0A1A24, 0xFF1D4A40);
        for (int layer = 0; layer < 2; layer++) {
            p.setColor(layer == 0 ? 0xFF12302A : 0xFF071512);
            for (int x = -40; x < WIDTH + 80; x += 90) {
                float base = 1010 + layer * 150, h = 220 + r.nextInt(220);
                Path tree = new Path();
                tree.moveTo(x, base - h);
                tree.lineTo(x + 80, base);
                tree.lineTo(x - 80, base);
                tree.close();
                c.drawPath(tree, p);
            }
            c.drawRect(0, 1005 + layer * 150, WIDTH, HEIGHT, p);
        }
    }

    private static void city(Canvas c, Paint p, Random r) {
        night(c, p, r, 0xFF160F33, 0xFF6A2C5C);
        for (int x = 0; x < WIDTH; ) {
            int width = 90 + r.nextInt(90), top = 620 + r.nextInt(380);
            p.setColor(0xFF0C0A18);
            c.drawRect(x, top, x + width - 8, HEIGHT, p);
            p.setColor(0xFFFFD27A);
            for (int wy = top + 24; wy < HEIGHT - 30; wy += 48)
                for (int wx = x + 14; wx < x + width - 34; wx += 34)
                    if (r.nextInt(3) == 0) c.drawRect(wx, wy, wx + 16, wy + 24, p);
            x += width;
        }
    }

    private static void ocean(Canvas c, Paint p, Random r) {
        night(c, p, r, 0xFF071633, 0xFF1C4E78);
        gradientWater(c, p, 800, 0xFF17658A, 0xFF03131F);
    }

    private static void space(Canvas c, Paint p, Random r) {
        gradient(c, p, 0xFF02010A, 0xFF1A0B33);
        dots(c, p, r, 0xDDFFFFFF, 220, HEIGHT, 3);
        float x = 150 + r.nextInt(420);
        p.setColor(0xFFC9713F);
        c.drawCircle(x, 260, 120, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(16);
        p.setColor(0xFFE8C58B);
        c.drawOval(x - 200, 225, x + 200, 305, p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF3C4A78);
        c.drawCircle(120, 1340, 320, p);
    }

    /** Transparent layer with the words; it stays still while the background moves. */
    static Bitmap captions(ScriptPackage script, int index) {
        Bitmap bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        TextPaint caption = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        caption.setColor(Color.WHITE);
        caption.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        caption.setTextSize(60);
        caption.setShadowLayer(14, 0, 4, 0xFF000000);
        ScriptPackage.Scene scene = script.scenes.get(index);
        String headline = scene.caption.isEmpty() ? ScriptPackage.shorten(scene.narration, 60) : scene.caption;
        text(canvas, headline, caption, 400);
        // Don't print the same sentence twice.
        if (!headline.equals(scene.narration)) {
            caption.setTextSize(32);
            caption.setColor(0xFFE2D6FF);
            text(canvas, scene.narration, caption, 880);
        }
        return bitmap;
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
