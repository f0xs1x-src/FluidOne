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
import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;

/**
 * Modern single-choice picker: a bottom sheet that slides up from the screen edge, has a drag
 * handle line on top (drag it down, tap outside or press back to close), and whose rows fade /
 * rise in one after another.
 */
final class OptionSheet {

    interface OnPick {
        void onPick(int index);
    }

    private OptionSheet() {
    }

    static void show(Activity activity, String title, String[] labels, int selected,
            OnPick onPick) {
        final BottomSheetDialog dialog = new BottomSheetDialog(activity);
        final int accent = MaterialYouPalette.primary(activity);
        final int onSurface = MaterialYouPalette.onSurface(activity);
        final int outline = MaterialYouPalette.outline(activity);

        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, 0, 0, dp(activity, 24));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(MaterialYouPalette.surfaceContainer(activity));
        float r = dp(activity, 28);
        bg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        content.setBackground(bg);

        // Drag handle line.
        View handle = new View(activity);
        GradientDrawable hb = new GradientDrawable();
        hb.setColor(outline);
        hb.setAlpha(140);
        hb.setCornerRadius(dp(activity, 2));
        handle.setBackground(hb);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                dp(activity, 36), dp(activity, 4));
        hlp.gravity = Gravity.CENTER_HORIZONTAL;
        hlp.topMargin = dp(activity, 12);
        hlp.bottomMargin = dp(activity, 8);
        content.addView(handle, hlp);

        TextView titleView = new TextView(activity);
        titleView.setText(title);
        titleView.setTextSize(20f);
        titleView.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        titleView.setTextColor(onSurface);
        titleView.setPadding(dp(activity, 24), dp(activity, 8), dp(activity, 24),
                dp(activity, 10));
        content.addView(titleView, new LinearLayout.LayoutParams(-1, -2));

        final View[] rows = new View[labels.length];
        final RadioDot[] dots = new RadioDot[labels.length];
        final TextView[] texts = new TextView[labels.length];
        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(activity, 24), 0, dp(activity, 24), 0);
            row.setBackground(new PressHighlightDrawable(
                    SettingsUiHelper.isDark(activity) ? 0x26FFFFFF : 0x1A000000,
                    dp(activity, 16), dp(activity, 16), dp(activity, 12), dp(activity, 2)));
            row.setClickable(true);

            TextView text = new TextView(activity);
            text.setText(labels[i]);
            text.setTextSize(16f);
            text.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            text.setTextColor(i == selected ? accent : onSurface);
            row.addView(text, new LinearLayout.LayoutParams(0, -2, 1f));

            RadioDot dot = new RadioDot(activity, outline, accent, i == selected);
            row.addView(dot, new LinearLayout.LayoutParams(dp(activity, 24), dp(activity, 24)));

            row.setOnClickListener(v -> {
                for (int j = 0; j < dots.length; j++) {
                    dots[j].setChecked(j == index, true);
                    texts[j].setTextColor(j == index ? accent : onSurface);
                }
                // Let the check animate, then close the sheet and apply.
                new Handler(Looper.getMainLooper()).postDelayed(() -> {
                    dialog.dismiss();
                    new Handler(Looper.getMainLooper()).postDelayed(
                            () -> onPick.onPick(index), 240);
                }, 170);
            });
            content.addView(row, new LinearLayout.LayoutParams(-1, dp(activity, 56)));
            rows[i] = row;
            dots[i] = dot;
            texts[i] = text;
        }

        dialog.setContentView(content);
        dialog.setOnShowListener(d -> {
            FrameLayout sheet = dialog.findViewById(
                    com.google.android.material.R.id.design_bottom_sheet);
            if (sheet != null) {
                sheet.setBackgroundColor(Color.TRANSPARENT);
                BottomSheetBehavior<FrameLayout> behavior = BottomSheetBehavior.from(sheet);
                behavior.setSkipCollapsed(true);
                behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
            }
            // Rows rise in one after another while the sheet slides up.
            for (int i = 0; i < rows.length; i++) {
                rows[i].setAlpha(0f);
                rows[i].setTranslationY(dp(activity, 18));
                rows[i].animate().alpha(1f).translationY(0f)
                        .setStartDelay(120L + i * 45L).setDuration(320)
                        .setInterpolator(new DecelerateInterpolator(1.6f)).start();
            }
        });
        dialog.show();
    }

    private static int dp(Context ctx, int v) {
        return SettingsUiHelper.dp(ctx, v);
    }

    /** Radio indicator whose inner dot grows in / out when the selection changes. */
    private static final class RadioDot extends View {
        private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int offColor;
        private final int onColor;
        private float level;
        private ValueAnimator anim;

        RadioDot(Context ctx, int offColor, int onColor, boolean checked) {
            super(ctx);
            this.offColor = offColor;
            this.onColor = onColor;
            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(dp(ctx, 2));
            dot.setStyle(Paint.Style.FILL);
            level = checked ? 1f : 0f;
        }

        void setChecked(boolean checked, boolean animate) {
            float target = checked ? 1f : 0f;
            if (anim != null) {
                anim.cancel();
            }
            if (!animate) {
                level = target;
                invalidate();
                return;
            }
            anim = ValueAnimator.ofFloat(level, target);
            anim.setDuration(220);
            anim.addUpdateListener(a -> {
                level = (float) a.getAnimatedValue();
                invalidate();
            });
            anim.start();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float radius = Math.min(cx, cy) - ring.getStrokeWidth() / 2f;
            ring.setColor(blend(offColor, onColor, level));
            canvas.drawCircle(cx, cy, radius, ring);
            if (level > 0.01f) {
                dot.setColor(onColor);
                canvas.drawCircle(cx, cy, (radius - dp(getContext(), 4)) * level, dot);
            }
        }

        private static int blend(int from, int to, float t) {
            int a = Math.round(Color.alpha(from) + (Color.alpha(to) - Color.alpha(from)) * t);
            int r = Math.round(Color.red(from) + (Color.red(to) - Color.red(from)) * t);
            int g = Math.round(Color.green(from) + (Color.green(to) - Color.green(from)) * t);
            int b = Math.round(Color.blue(from) + (Color.blue(to) - Color.blue(from)) * t);
            return Color.argb(a, r, g, b);
        }
    }
}
