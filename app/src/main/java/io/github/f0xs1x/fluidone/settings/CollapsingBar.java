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

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.TextView;
import io.github.f0xs1x.fluidone.R;

/**
 * One UI / Material style collapsing header. The large centered title lives inside the scroll
 * content; while the user scrolls it shrinks and fades out, and a compact top bar (optional back
 * button + small title on the left) fades in on top of the content.
 */
final class CollapsingBar {
    private final Context ctx;
    private final FrameLayout frame;
    private final FrameLayout bar;
    private final View barBg;
    private final View barFade;
    private final TextView smallTitle;
    private final ImageView back;
    private final ScrollView scroll;
    private final View header;
    private final int baseColor;
    private int topInset;
    private float progress = -1f;

    private CollapsingBar(Context ctx, ScrollView scroll, View header, String title,
            View.OnClickListener onBack) {
        this.ctx = ctx;
        this.scroll = scroll;
        this.header = header;
        this.baseColor = SettingsUiHelper.bgColor(ctx);

        frame = new FrameLayout(ctx);
        frame.addView(scroll, new FrameLayout.LayoutParams(-1, -1));

        bar = new FrameLayout(ctx);
        barBg = new View(ctx);
        barBg.setBackgroundColor(baseColor);
        barBg.setAlpha(0f);
        bar.addView(barBg, new FrameLayout.LayoutParams(-1, -1));

        barFade = new CornerMask(ctx, baseColor, dp(CORNER_DP));
        barFade.setAlpha(0f);
        frame.addView(barFade, new FrameLayout.LayoutParams(-1, dp(CORNER_DP)));

        int leftPad = dp(18);
        smallTitle = new TextView(ctx);
        smallTitle.setText(title);
        smallTitle.setTextSize(20f);
        smallTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        smallTitle.setTextColor(SettingsUiHelper.textPrimary(ctx));
        smallTitle.setSingleLine(true);
        smallTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
        smallTitle.setAlpha(0f);
        FrameLayout.LayoutParams tl = new FrameLayout.LayoutParams(-1, dp(44));
        tl.leftMargin = onBack != null ? leftPad + dp(44) + dp(12) : leftPad;
        tl.rightMargin = dp(18);
        smallTitle.setGravity(Gravity.CENTER_VERTICAL);
        bar.addView(smallTitle, tl);

        if (onBack != null) {
            back = new ImageView(ctx);
            back.setImageResource(R.drawable.ic_arrow_back);
            back.setScaleType(ImageView.ScaleType.CENTER);
            back.setColorFilter(MaterialYouPalette.onPrimaryContainer(ctx));
            back.setContentDescription("Back");
            back.setBackground(SettingsUiHelper.circleRipple(
                    ctx, MaterialYouPalette.primaryContainer(ctx)));
            back.setOnClickListener(onBack);
            FrameLayout.LayoutParams bl = new FrameLayout.LayoutParams(dp(44), dp(44));
            bl.leftMargin = leftPad;
            bar.addView(back, bl);
        } else {
            back = null;
        }

        frame.addView(bar, new FrameLayout.LayoutParams(-1, dp(BAR_DP)));
        applyInset();

        scroll.setOnScrollChangeListener((v, x, y, ox, oy) -> update());
        scroll.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            ensureScrollable();
            update();
        });
        header.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> update());
    }

    /** Height of the compact bar below the status bar, and the top padding content must keep. */
    static final int BAR_DP = 64;

    /**
     * @param onBack back button handler, or null for a tab page without a back button
     * @param ownInsets true when this frame is the activity's content root and should read the
     *                  status bar height itself; false when the caller feeds it via
     *                  {@link #setTopInset(int)}
     */
    static CollapsingBar attach(Context ctx, ScrollView scroll, View header, String title,
            View.OnClickListener onBack, boolean ownInsets) {
        CollapsingBar cb = new CollapsingBar(ctx, scroll, header, title, onBack);
        if (ownInsets) {
            cb.frame.setOnApplyWindowInsetsListener((v, insets) -> {
                cb.setTopInset(insets.getInsets(WindowInsets.Type.systemBars()).top);
                return insets;
            });
        }
        return cb;
    }

    View getView() {
        return frame;
    }

    void setTopInset(int px) {
        if (px == topInset) {
            return;
        }
        topInset = px;
        applyInset();
    }

    private void applyInset() {
        ViewGroup.LayoutParams lp = bar.getLayoutParams();
        lp.height = topInset + dp(BAR_DP);
        bar.setLayoutParams(lp);
        FrameLayout.LayoutParams fl = (FrameLayout.LayoutParams) barFade.getLayoutParams();
        fl.topMargin = topInset + dp(BAR_DP);
        barFade.setLayoutParams(fl);
        FrameLayout.LayoutParams tl = (FrameLayout.LayoutParams) smallTitle.getLayoutParams();
        tl.topMargin = topInset + dp(10);
        smallTitle.setLayoutParams(tl);
        if (back != null) {
            FrameLayout.LayoutParams bl = (FrameLayout.LayoutParams) back.getLayoutParams();
            bl.topMargin = topInset + dp(10);
            back.setLayoutParams(bl);
        }
        update();
    }

    private float target = -1f;
    private android.animation.ValueAnimator collapseAnim;

    /**
     * Collapsed or expanded is a state, not a scroll position: once the page has moved a little
     * the header animates all the way to its compact form (and back), so it can never hang
     * half-way when the page is too short to scroll far.
     */
    private void update() {
        float want = scroll.getScrollY() > dp(COLLAPSE_AT_DP) ? 1f
                : (scroll.getScrollY() < dp(COLLAPSE_AT_DP / 2) ? 0f : (target < 0f ? 0f : target));
        if (want == target) {
            return;
        }
        float first = target;
        target = want;
        if (first < 0f) {
            progress = want;
            apply(want);
            return;
        }
        if (collapseAnim != null) {
            collapseAnim.cancel();
        }
        collapseAnim = android.animation.ValueAnimator.ofFloat(progress, want);
        collapseAnim.setDuration(240);
        collapseAnim.setInterpolator(new android.view.animation.PathInterpolator(0.2f, 0f, 0f, 1f));
        collapseAnim.addUpdateListener(a -> {
            progress = (float) a.getAnimatedValue();
            apply(progress);
        });
        collapseAnim.start();
    }

    private void apply(float p) {
        header.setAlpha(1f - clamp(p * 1.6f));
        header.setTranslationY(-p * dp(14));
        float small = clamp((p - 0.3f) / 0.7f);
        smallTitle.setAlpha(small);
        smallTitle.setTranslationY((1f - small) * dp(8));
        barBg.setAlpha(p);
        barFade.setAlpha(p);
    }

    private static final int COLLAPSE_AT_DP = 28;

    /**
     * Short pages (all categories closed) can't scroll, so the compact title would never appear.
     * Give the content just enough extra height that the page can always scroll far enough to
     * collapse the header.
     */
    private void ensureScrollable() {
        View child = scroll.getChildAt(0);
        if (child == null || scroll.getHeight() == 0) {
            return;
        }
        int viewport = scroll.getHeight() - scroll.getPaddingTop() - scroll.getPaddingBottom();
        int wanted = viewport + dp(COLLAPSE_AT_DP + 40);
        if (child.getMinimumHeight() < wanted && child.getHeight() < wanted) {
            child.setMinimumHeight(wanted);
        }
    }

    /** Top of {@code v} in the scroll content's coordinate space (including scroll padding). */
    private int offsetInScroll(View v, int[] unused) {
        int y = 0;
        View cur = v;
        while (cur != null && cur != scroll) {
            y += cur.getTop();
            if (!(cur.getParent() instanceof View)) {
                break;
            }
            cur = (View) cur.getParent();
        }
        return y;
    }

    private static float clamp(float v) {
        return v < 0f ? 0f : Math.min(v, 1f);
    }

    private int dp(float v) {
        return Math.round(ctx.getResources().getDisplayMetrics().density * v);
    }

    /** Corner radius of the content area where it tucks under the compact bar. */
    private static final int CORNER_DP = 24;

    /**
     * Two "inverse" quarter-circles in the page colour. Placed right under the compact bar they
     * make the scrolling content look like a sheet with rounded top corners, instead of being
     * cut off by a hard line or a blurry fade.
     */
    private static final class CornerMask extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF oval = new RectF();
        private final float radius;

        CornerMask(Context ctx, int color, float radius) {
            super(ctx);
            this.radius = radius;
            paint.setColor(color);
            paint.setStyle(Paint.Style.FILL);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float r = radius;
            path.reset();
            // left corner
            path.moveTo(0f, 0f);
            path.lineTo(r, 0f);
            oval.set(0f, 0f, 2f * r, 2f * r);
            path.arcTo(oval, 270f, -90f, false);
            path.close();
            // right corner
            path.moveTo(w, 0f);
            path.lineTo(w - r, 0f);
            oval.set(w - 2f * r, 0f, w, 2f * r);
            path.arcTo(oval, 270f, 90f, false);
            path.close();
            canvas.drawPath(path, paint);
        }
    }
}
