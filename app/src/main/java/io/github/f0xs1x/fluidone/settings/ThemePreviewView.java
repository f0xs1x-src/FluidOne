package io.github.f0xs1x.fluidone.settings;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/**
 * Small landscape screen mockup used by the Light / Auto / Dark theme picker. Drawn with plain
 * canvas primitives so the preview follows the wallpaper-derived accent color without assets.
 */
final class ThemePreviewView extends View {

    static final int LIGHT = 0;
    static final int AUTO = 1;
    static final int DARK = 2;

    private static final int LIGHT_SCREEN = 0xFFF7F4FA;
    private static final int LIGHT_LINE = 0xFFD9D3DD;
    private static final int DARK_SCREEN = 0xFF141218;
    private static final int DARK_LINE = 0xFF2F2C35;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final RectF half = new RectF();
    private final Path clip = new Path();

    private int mode = LIGHT;
    private int accent = 0xFF6750A4;
    private int outline = 0xFF79747E;

    ThemePreviewView(Context ctx) {
        super(ctx);
    }

    void setMode(int mode) {
        this.mode = mode;
        invalidate();
    }

    void setAccent(int accent) {
        this.accent = accent;
        invalidate();
    }

    void setOutline(int outline) {
        this.outline = outline;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        float d = getResources().getDisplayMetrics().density;

        float inset = d * 1.5f;
        float outerRadius = d * 11f;
        rect.set(inset, inset, w - inset, h - inset);

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(isSelected() ? accent : outline);
        paint.setAlpha(isSelected() ? 255 : 90);
        canvas.drawRoundRect(rect, outerRadius, outerRadius, paint);

        float border = isSelected() ? d * 2.2f : d * 1.1f;
        RectF screen = new RectF(
                rect.left + border, rect.top + border,
                rect.right - border, rect.bottom - border);
        float screenRadius = Math.max(d * 4f, outerRadius - border);

        clip.reset();
        clip.addRoundRect(screen, screenRadius, screenRadius, Path.Direction.CW);

        if (mode == AUTO) {
            float mid = screen.centerX();

            canvas.save();
            canvas.clipPath(clip);
            canvas.clipRect(screen.left, screen.top, mid, screen.bottom);
            half.set(screen.left, screen.top, mid, screen.bottom);
            drawScheme(canvas, half, true, d);
            canvas.restore();

            canvas.save();
            canvas.clipPath(clip);
            canvas.clipRect(mid, screen.top, screen.right, screen.bottom);
            half.set(mid, screen.top, screen.right, screen.bottom);
            drawScheme(canvas, half, false, d);
            canvas.restore();

            paint.setColor(0x33808080);
            canvas.drawRect(mid - d * 0.5f, screen.top, mid + d * 0.5f, screen.bottom, paint);
        } else {
            canvas.save();
            canvas.clipPath(clip);
            drawScheme(canvas, screen, mode == LIGHT, d);
            canvas.restore();
        }
    }

    private void drawScheme(Canvas canvas, RectF s, boolean light, float d) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(light ? LIGHT_SCREEN : DARK_SCREEN);
        canvas.drawRect(s, paint);

        // Accent status dot, like the reference's blue notification marker.
        paint.setColor(accent);
        canvas.drawCircle(s.left + s.width() * 0.22f, s.top + s.height() * 0.28f,
                d * 2.2f, paint);

        // Two accent content lines plus a small lower bar.
        paint.setColor(accent);
        float lineH = d * 3.4f;
        float left = s.left + s.width() * 0.12f;
        rect.set(left, s.top + s.height() * 0.42f - lineH / 2f,
                s.right - s.width() * 0.24f, s.top + s.height() * 0.42f + lineH / 2f);
        canvas.drawRoundRect(rect, lineH, lineH, paint);
        rect.set(left, s.top + s.height() * 0.62f - lineH / 2f,
                s.right - s.width() * 0.42f, s.top + s.height() * 0.62f + lineH / 2f);
        canvas.drawRoundRect(rect, lineH, lineH, paint);

        paint.setColor(light ? LIGHT_LINE : DARK_LINE);
        float barW = s.width() * 0.44f;
        float barH = d * 4f;
        rect.set(s.centerX() - barW / 2f, s.bottom - d * 9f,
                s.centerX() + barW / 2f, s.bottom - d * 9f + barH);
        canvas.drawRoundRect(rect, barH, barH, paint);
    }
}
