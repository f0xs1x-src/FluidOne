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
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Segmented control with a single indicator that slides (and stretches slightly) from the old
 * option to the new one, while the label colours cross-fade.
 */
final class SlidingSegmentedControl extends FrameLayout {

    interface OnSelect {
        void onSelect(int index);
    }

    private final View indicator;
    private final TextView[] items;
    private final int pad;
    private final int onColor;
    private final int offColor;
    private final OnSelect onSelect;
    private final int touchSlop;
    private int selected;
    private float fraction;          // continuous indicator position (0..n-1)
    private ValueAnimator anim;

    SlidingSegmentedControl(Context ctx, String[] labels, int trackColor, int indicatorColor,
            int onColor, int offColor, float textSp, int trackRadiusDp, int selected,
            OnSelect callback) {
        super(ctx);
        float d = ctx.getResources().getDisplayMetrics().density;
        this.pad = Math.round(4 * d);
        this.onColor = onColor;
        this.offColor = offColor;
        this.onSelect = callback;
        this.touchSlop = android.view.ViewConfiguration.get(ctx).getScaledTouchSlop();
        this.selected = selected;
        this.fraction = selected;

        GradientDrawable track = new GradientDrawable();
        track.setColor(trackColor);
        track.setCornerRadius(trackRadiusDp * d);
        setBackground(track);
        setPadding(pad, pad, pad, pad);

        // The indicator is positioned by hand in onLayout, so it must not take part in
        // measuring: a plain View measured with AT_MOST (which happens while a parent is being
        // height-animated) would otherwise grow to fill all the available height.
        indicator = new View(ctx) {
            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                setMeasuredDimension(0, 0);
            }
        };
        GradientDrawable ind = new GradientDrawable();
        ind.setColor(indicatorColor);
        ind.setCornerRadius((trackRadiusDp - 4) * d);
        indicator.setBackground(ind);
        addView(indicator, new LayoutParams(-2, -2));

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        items = new TextView[labels.length];
        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            TextView tv = new TextView(ctx);
            tv.setText(labels[i]);
            tv.setTextSize(textSp);
            tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            tv.setGravity(Gravity.CENTER);
            tv.setSingleLine(true);
            tv.setPadding(Math.round(6 * d), Math.round(10 * d), Math.round(6 * d), Math.round(10 * d));
            tv.setTextColor(i == selected ? onColor : offColor);
            tv.setOnClickListener(v -> {
                if (index != this.selected) {
                    setSelected(index, true);
                    if (callback != null) {
                        callback.onSelect(index);
                    }
                }
            });
            items[i] = tv;
            row.addView(tv, new LinearLayout.LayoutParams(0, -2, 1f));
        }
        addView(row, new LayoutParams(-1, -2));
    }

    int getSelected() {
        return selected;
    }

    void setSelected(int index, boolean animate) {
        if (index == selected && anim == null && fraction == index) {
            return;
        }
        selected = index;
        if (anim != null) {
            anim.cancel();
        }
        if (!animate || !isLaidOut() || getWidth() == 0) {
            fraction = index;
            applyIndicator();
            applyColors();
            return;
        }
        settleTo(index);
    }

    /** Slides the indicator from wherever it is (even mid-drag) to {@code index}. */
    private void settleTo(int index) {
        final float start = fraction;
        if (anim != null) {
            anim.cancel();
        }
        anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(340);
        anim.setInterpolator(new PathInterpolator(0.2f, 0f, 0f, 1f));
        anim.addUpdateListener(a -> {
            float t = (float) a.getAnimatedValue();
            fraction = start + (index - start) * t;
            applyIndicator();
            applyColors();
        });
        anim.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                anim = null;
            }

            @Override
            public void onAnimationCancel(android.animation.Animator animation) {
                anim = null;
            }
        });
        anim.start();
    }

    /** Label colours follow the indicator, so they cross-fade while it travels or is dragged. */
    private void applyColors() {
        for (int i = 0; i < items.length; i++) {
            float w = Math.max(0f, 1f - Math.abs(fraction - i));
            items[i].setTextColor(blend(offColor, onColor, w));
        }
    }

    // ---------------------------------------------------------------- dragging

    private float downX;
    private boolean dragging;

    @Override
    public boolean onInterceptTouchEvent(android.view.MotionEvent e) {
        switch (e.getActionMasked()) {
            case android.view.MotionEvent.ACTION_DOWN:
                downX = e.getX();
                dragging = false;
                break;
            case android.view.MotionEvent.ACTION_MOVE:
                if (!dragging && Math.abs(e.getX() - downX) > touchSlop) {
                    startDrag();
                }
                break;
            default:
                break;
        }
        return dragging;
    }

    private void startDrag() {
        dragging = true;
        if (anim != null) {
            anim.cancel();
        }
        if (getParent() != null) {
            getParent().requestDisallowInterceptTouchEvent(true);
        }
    }

    @Override
    public boolean onTouchEvent(android.view.MotionEvent e) {
        if (!dragging) {
            return super.onTouchEvent(e);
        }
        switch (e.getActionMasked()) {
            case android.view.MotionEvent.ACTION_MOVE:
                moveIndicatorTo(e.getX());
                return true;
            case android.view.MotionEvent.ACTION_UP:
            case android.view.MotionEvent.ACTION_CANCEL:
                dragging = false;
                int target = Math.max(0, Math.min(items.length - 1, Math.round(fraction)));
                boolean changed = target != selected;
                selected = target;
                settleTo(target);
                if (changed && onSelect != null && e.getActionMasked()
                        == android.view.MotionEvent.ACTION_UP) {
                    onSelect.onSelect(target);
                }
                return true;
            default:
                return true;
        }
    }

    /** Centres the indicator under the finger (clamped to the first and last option). */
    private void moveIndicatorTo(float x) {
        float itemW = (getWidth() - 2f * pad) / items.length;
        float f = (x - pad - itemW / 2f) / itemW;
        fraction = Math.max(0f, Math.min(items.length - 1f, f));
        applyIndicator();
        applyColors();
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        int w = r - l;
        int h = b - t;
        int itemW = (w - 2 * pad) / items.length;
        indicator.layout(pad, pad, pad + itemW, h - pad);
        applyIndicator();
    }

    private void applyIndicator() {
        int itemW = (getWidth() - 2 * pad) / items.length;
        indicator.setTranslationX(fraction * itemW);
        // Slight stretch while travelling between two options gives the slide a fluid feel.
        float f = fraction - (float) Math.floor(fraction);
        indicator.setScaleX(1f + 0.18f * (float) Math.sin(Math.PI * f));
    }

    private static int blend(int from, int to, float t) {
        int a = Math.round(Color.alpha(from) + (Color.alpha(to) - Color.alpha(from)) * t);
        int r = Math.round(Color.red(from) + (Color.red(to) - Color.red(from)) * t);
        int g = Math.round(Color.green(from) + (Color.green(to) - Color.green(from)) * t);
        int b = Math.round(Color.blue(from) + (Color.blue(to) - Color.blue(from)) * t);
        return Color.argb(a, r, g, b);
    }
}
