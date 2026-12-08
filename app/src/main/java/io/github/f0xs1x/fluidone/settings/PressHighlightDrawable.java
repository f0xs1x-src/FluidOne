/*
 * FluidOne - Xposed module for One UI animations
 * Copyright (C) 2026 Orvex
 * Copyright (C) 2026 Orvex Studio
 *
 * Portions of this file are derived from CherryPick Icons
 * (CPI-Kostubet-Edition) by Kostubet and its contributors,
 * https://github.com/Kostubet/CPI-Kostubet-Edition
 * licensed under the GNU General Public License v3.0.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package io.github.f0xs1x.fluidone.settings;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/**
 * Press highlight drawn by hand: a rounded rectangle (independent corner radii, optional inset)
 * that fades in while the view is pressed and fades out on release.
 *
 * Unlike RippleDrawable it has exactly the shape it is given on every device, never reports
 * padding (so it can't silently overwrite a view's padding the way InsetDrawable does) and never
 * shows a half-grown circle with straight edges.
 */
final class PressHighlightDrawable extends Drawable {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();
    private final float[] radii;
    private final int color;
    private final float insetX;
    private final float insetY;
    private float level;
    private boolean pressed;
    private ValueAnimator anim;

    PressHighlightDrawable(int color, float topRadius, float bottomRadius,
            float insetX, float insetY) {
        this.color = color;
        this.radii = new float[]{topRadius, topRadius, topRadius, topRadius,
                bottomRadius, bottomRadius, bottomRadius, bottomRadius};
        this.insetX = insetX;
        this.insetY = insetY;
    }

    @Override
    public void draw(Canvas canvas) {
        if (level <= 0.001f) {
            return;
        }
        rect.set(getBounds());
        rect.inset(insetX, insetY);
        path.reset();
        path.addRoundRect(rect, radii, Path.Direction.CW);
        paint.setColor(color);
        paint.setAlpha(Math.round(((color >>> 24) & 0xFF) * level));
        canvas.drawPath(path, paint);
    }

    @Override
    public boolean isStateful() {
        return true;
    }

    @Override
    protected boolean onStateChange(int[] state) {
        boolean nowPressed = false;
        for (int s : state) {
            if (s == android.R.attr.state_pressed) {
                nowPressed = true;
                break;
            }
        }
        if (nowPressed != pressed) {
            pressed = nowPressed;
            animateTo(pressed ? 1f : 0f, pressed ? 70 : 260);
            return true;
        }
        return false;
    }

    private void animateTo(float target, long duration) {
        if (anim != null) {
            anim.cancel();
        }
        anim = ValueAnimator.ofFloat(level, target);
        anim.setDuration(duration);
        anim.addUpdateListener(a -> {
            level = (float) a.getAnimatedValue();
            invalidateSelf();
        });
        anim.start();
    }

    @Override
    public void setAlpha(int alpha) {
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
