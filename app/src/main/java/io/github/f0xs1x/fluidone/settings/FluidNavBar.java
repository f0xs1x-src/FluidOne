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
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewOutlineProvider;
import androidx.viewpager.widget.ViewPager;

/**
 * Floating pill navigation bar. Every tab shows only its icon, except the selected one, which
 * grows into a pill holding the icon and its label. The pill slides and changes width together
 * with the pager (tap, swipe the pages, or drag along the bar) and everything is drawn by hand
 * in one view, so no child layout can introduce square edges.
 */
final class FluidNavBar extends View {
    private final ViewPager pager;
    private final String[] labels;
    private final Drawable[] icons;
    private final float[] labelWidth;

    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    private final int idleColor;
    private final int onPillColor;
    private final int touchSlop;
    private final float barH;
    private final float pillH;
    private final float iconSize;
    private final float gap;
    private final float padH;
    private final float edgePad;
    private final float idleWidth;
    private final float[] itemWidth;
    private final float[] itemCx;
    private float barLeft;
    private float barWidth;

    private float position;
    private int pressedIndex = -1;
    private float pressLevel;
    private ValueAnimator pressAnim;
    private float downX;
    private float lastX;
    private boolean dragging;

    FluidNavBar(Context ctx, String[] labels, int[] iconRes, ViewPager pager) {
        super(ctx);
        this.pager = pager;
        this.labels = labels;
        float d = ctx.getResources().getDisplayMetrics().density;
        barH = 64f * d;
        pillH = 48f * d;
        iconSize = 24f * d;
        gap = 8f * d;
        padH = 18f * d;
        edgePad = 8f * d;
        idleWidth = 56f * d;
        touchSlop = ViewConfiguration.get(ctx).getScaledTouchSlop();

        idleColor = MaterialYouPalette.onSurfaceVariant(ctx);
        onPillColor = MaterialYouPalette.onPrimaryContainer(ctx);
        barPaint.setColor(MaterialYouPalette.surfaceContainer(ctx));
        pillPaint.setColor(MaterialYouPalette.primaryContainer(ctx));
        textPaint.setTextSize(14f * ctx.getResources().getDisplayMetrics().scaledDensity);
        textPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));

        icons = new Drawable[iconRes.length];
        labelWidth = new float[iconRes.length];
        itemWidth = new float[iconRes.length];
        itemCx = new float[iconRes.length];
        for (int i = 0; i < iconRes.length; i++) {
            icons[i] = ctx.getDrawable(iconRes[i]).mutate();
            labelWidth[i] = textPaint.measureText(labels[i]);
        }

        setElevation(10f * d);
        setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View v, Outline outline) {
                outline.setRoundRect(Math.round(barLeft), 0, Math.round(barLeft + barWidth),
                        v.getHeight(), v.getHeight() / 2f);
            }
        });
        setClickable(true);
    }

    /** Live pager position (page + scroll offset). */
    void setPosition(float p) {
        position = p;
        computeLayout();
        invalidateOutline();
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        computeLayout();
        invalidateOutline();
    }

    /**
     * The bar hugs its content and stays centred: idle tabs are icon-only, the selected tab is
     * as wide as its pill (icon + label), so a longer label makes the whole bar longer.
     */
    private void computeLayout() {
        int n = icons.length;
        float total = 0f;
        for (int i = 0; i < n; i++) {
            float weight = Math.max(0f, 1f - Math.abs(position - i));
            itemWidth[i] = idleWidth + weight * (pillWidth(i) - idleWidth);
            total += itemWidth[i];
        }
        barWidth = total + 2f * edgePad;
        barLeft = (getWidth() - barWidth) / 2f;
        float x = barLeft + edgePad;
        for (int i = 0; i < n; i++) {
            itemCx[i] = x + itemWidth[i] / 2f;
            x += itemWidth[i];
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), Math.round(barH));
    }

    private float pillWidth(int i) {
        return iconSize + gap + labelWidth[i] + 2f * padH;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float h = getHeight();
        canvas.drawRoundRect(barLeft, 0, barLeft + barWidth, h, h / 2f, h / 2f, barPaint);

        int n = icons.length;
        int i0 = Math.max(0, Math.min(n - 1, (int) Math.floor(position)));
        int i1 = Math.min(n - 1, i0 + 1);
        float f = i0 == i1 ? 0f : Math.max(0f, Math.min(1f, position - i0));

        // Sliding pill: its edges interpolate between the two neighbouring tabs' rectangles.
        float top = (h - pillH) / 2f;
        float l0 = itemCx[i0] - itemWidth[i0] / 2f;
        float r0 = itemCx[i0] + itemWidth[i0] / 2f;
        float l1 = itemCx[i1] - itemWidth[i1] / 2f;
        float r1 = itemCx[i1] + itemWidth[i1] / 2f;
        rect.set(l0 + (l1 - l0) * f, top, r0 + (r1 - r0) * f, top + pillH);
        canvas.drawRoundRect(rect, pillH / 2f, pillH / 2f, pillPaint);

        // Press feedback: a circle behind an idle icon, a lighter wash on the pill otherwise.
        if (pressedIndex >= 0 && pressLevel > 0.001f) {
            pressPaint.setColor(Color.WHITE);
            pressPaint.setAlpha(Math.round(40f * pressLevel));
            float weight = Math.max(0f, 1f - Math.abs(position - pressedIndex));
            if (weight > 0.5f) {
                canvas.drawRoundRect(rect, pillH / 2f, pillH / 2f, pressPaint);
            } else {
                canvas.drawCircle(itemCx[pressedIndex], h / 2f, pillH / 2f, pressPaint);
            }
        }

        for (int i = 0; i < n; i++) {
            float weight = Math.max(0f, 1f - Math.abs(position - i));
            float group = iconSize + weight * (gap + labelWidth[i]);
            float left = itemCx[i] - group / 2f;

            Drawable icon = icons[i];
            int color = blend(idleColor, onPillColor, weight);
            icon.setColorFilter(color, android.graphics.PorterDuff.Mode.SRC_IN);
            icon.setBounds(Math.round(left), Math.round(h / 2f - iconSize / 2f),
                    Math.round(left + iconSize), Math.round(h / 2f + iconSize / 2f));
            icon.draw(canvas);

            if (weight > 0.35f) {
                float a = Math.min(1f, (weight - 0.35f) / 0.65f);
                textPaint.setColor(onPillColor);
                textPaint.setAlpha(Math.round(255f * a));
                Paint.FontMetrics fm = textPaint.getFontMetrics();
                float baseline = h / 2f - (fm.ascent + fm.descent) / 2f;
                canvas.drawText(labels[i], left + iconSize + gap, baseline, textPaint);
            }
        }
    }

    // ------------------------------------------------------------------ touch

    private int hit(float x) {
        int best = 0;
        float bestDist = Float.MAX_VALUE;
        for (int i = 0; i < icons.length; i++) {
            float dist = Math.abs(x - itemCx[i]);
            if (dist < bestDist) {
                bestDist = dist;
                best = i;
            }
        }
        return best;
    }

    /** Finger travel that equals one page of scrolling: the distance between two tab centres. */
    private float travel() {
        if (icons.length < 2) {
            return 1f;
        }
        return Math.max(40f * getResources().getDisplayMetrics().density,
                Math.abs(itemCx[1] - itemCx[0]));
    }

    private void animatePress(float target) {
        if (pressAnim != null) {
            pressAnim.cancel();
        }
        pressAnim = ValueAnimator.ofFloat(pressLevel, target);
        pressAnim.setDuration(target > pressLevel ? 80 : 260);
        pressAnim.addUpdateListener(a -> {
            pressLevel = (float) a.getAnimatedValue();
            invalidate();
        });
        pressAnim.start();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (e.getX() < barLeft || e.getX() > barLeft + barWidth) {
                    return false; // outside the drawn bar: let the content below handle it
                }
                downX = e.getX();
                lastX = downX;
                dragging = false;
                pressedIndex = hit(downX);
                animatePress(1f);
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!dragging && Math.abs(e.getX() - downX) > touchSlop
                        && pager.beginFakeDrag()) {
                    dragging = true;
                    lastX = e.getX();
                    animatePress(0f);
                    if (getParent() != null) {
                        getParent().requestDisallowInterceptTouchEvent(true);
                    }
                }
                if (dragging && pager.isFakeDragging()) {
                    // One tab-to-tab distance of finger travel equals one page of scrolling.
                    pager.fakeDragBy(-(e.getX() - lastX) / travel() * pager.getWidth());
                    lastX = e.getX();
                }
                return true;
            case MotionEvent.ACTION_UP:
                if (dragging) {
                    if (pager.isFakeDragging()) {
                        pager.endFakeDrag();
                    }
                } else if (pressedIndex >= 0 && hit(e.getX()) == pressedIndex) {
                    pager.setCurrentItem(pressedIndex, true);
                    performClick();
                }
                dragging = false;
                animatePress(0f);
                return true;
            case MotionEvent.ACTION_CANCEL:
                if (dragging && pager.isFakeDragging()) {
                    pager.endFakeDrag();
                }
                dragging = false;
                animatePress(0f);
                return true;
            default:
                return true;
        }
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    private static int blend(int from, int to, float t) {
        int a = Math.round(Color.alpha(from) + (Color.alpha(to) - Color.alpha(from)) * t);
        int r = Math.round(Color.red(from) + (Color.red(to) - Color.red(from)) * t);
        int g = Math.round(Color.green(from) + (Color.green(to) - Color.green(from)) * t);
        int b = Math.round(Color.blue(from) + (Color.blue(to) - Color.blue(from)) * t);
        return Color.argb(a, r, g, b);
    }
}
