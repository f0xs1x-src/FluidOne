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
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.graphics.Outline;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import com.google.android.material.materialswitch.MaterialSwitch;
import io.github.f0xs1x.fluidone.R;
import java.util.List;
import java.util.function.Supplier;

/** Shared Material You + MIUI-inspired programmatic UI builders for FluidOne settings activities. */
public final class SettingsUiHelper {

    private SettingsUiHelper() {}

    public static int dp(Context ctx, int value) {
        return Math.round(value * ctx.getResources().getDisplayMetrics().density);
    }

    public static boolean isDark(Context ctx) {
        int night = ctx.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return night == Configuration.UI_MODE_NIGHT_YES;
    }

    /** Dynamic (wallpaper-derived) accent - replaces the old fixed iOS blue. */
    public static int accent(Context ctx) {
        return MaterialYouPalette.primary(ctx);
    }

    public static int destructive(Context ctx) {
        return MaterialYouPalette.error(ctx);
    }

    public static int bgColor(Context ctx) {
        return MaterialYouPalette.background(ctx);
    }

    public static int cardColor(Context ctx) {
        return MaterialYouPalette.surfaceContainer(ctx);
    }

    public static int subtleFillColor(Context ctx) {
        return MaterialYouPalette.surfaceContainerHigh(ctx);
    }

    public static int dividerColor(Context ctx) {
        int outline = MaterialYouPalette.outline(ctx);
        return (0x30 << 24) | (outline & 0x00FFFFFF);
    }

    public static int textPrimary(Context ctx) {
        return MaterialYouPalette.onSurface(ctx);
    }

    public static int textSecondary(Context ctx) {
        return MaterialYouPalette.onSurfaceVariant(ctx);
    }

    public static GradientDrawable createRoundedRect(int color, int radiusPx) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radiusPx);
        return d;
    }

    public static android.graphics.drawable.Drawable roundedRipple(Context ctx, int fillColor, int radiusPx) {
        int maskColor = isDark(ctx) ? 0x26FFFFFF : 0x1A000000;
        GradientDrawable content = createRoundedRect(fillColor, radiusPx);
        GradientDrawable mask = createRoundedRect(Color.WHITE, radiusPx);
        return new RippleDrawable(ColorStateList.valueOf(maskColor), content, mask);
    }

    /**
     * Press feedback for a row that fills a whole card (or the top / bottom row of a grouped
     * card). The ripple mask itself carries the card's corner radii, so the highlight always
     * has the exact outline of the card and never shows square corners.
     */
    public static android.graphics.drawable.Drawable cardRipple(
            Context ctx, int topRadiusPx, int bottomRadiusPx) {
        int color = isDark(ctx) ? 0x26FFFFFF : 0x1A000000;
        return new PressHighlightDrawable(color, topRadiusPx, bottomRadiusPx, 0f, 0f);
    }

    /** Rounded "pill" press feedback, slightly inset, for rows inside an expanded card. */
    public static android.graphics.drawable.Drawable pillRipple(Context ctx) {
        int color = isDark(ctx) ? 0x26FFFFFF : 0x1A000000;
        return new PressHighlightDrawable(
                color, dp(ctx, 14), dp(ctx, 14), dp(ctx, 8), dp(ctx, 2));
    }

    /** Kept for existing callers: the inset pill used for rows inside expanded cards. */
    public static android.graphics.drawable.Drawable flatRipple(Context ctx) {
        return pillRipple(ctx);
    }

    /**
     * Colours a Material switch from the app palette. MaterialSwitch otherwise reads the Material
     * theme's colours, which ignore the colour theme picked in Settings, so it kept the default
     * blue no matter which accent was chosen.
     */
    public static void styleSwitch(Context ctx, MaterialSwitch sw) {
        int primary = MaterialYouPalette.primary(ctx);
        int onPrimary = MaterialYouPalette.onPrimary(ctx);
        int trackOff = MaterialYouPalette.surfaceContainerHigh(ctx);
        int outline = MaterialYouPalette.outline(ctx);
        int[][] states = {new int[]{android.R.attr.state_checked}, new int[]{}};
        sw.setTrackTintList(new ColorStateList(states, new int[]{primary, trackOff}));
        sw.setThumbTintList(new ColorStateList(states, new int[]{onPrimary, outline}));
        sw.setTrackDecorationTintList(
                new ColorStateList(states, new int[]{Color.TRANSPARENT, outline}));
        sw.setThumbIconTintList(new ColorStateList(states, new int[]{primary, trackOff}));
    }

    /** Dialog buttons otherwise use the Material theme's blue instead of the chosen accent. */
    public static void tintDialog(androidx.appcompat.app.AlertDialog dialog) {
        int accent = accent(dialog.getContext());
        int[] which = {android.content.DialogInterface.BUTTON_POSITIVE,
                android.content.DialogInterface.BUTTON_NEGATIVE,
                android.content.DialogInterface.BUTTON_NEUTRAL};
        for (int w : which) {
            android.widget.Button b = dialog.getButton(w);
            if (b != null) {
                b.setTextColor(accent);
            }
        }
    }

    /**
     * Vector chevron used at the end of every navigable row. It is an image, not a text glyph,
     * so it sits exactly in the vertical middle of the row instead of riding on a text baseline.
     */
    public static ImageView chevron(Context ctx, int color) {
        ImageView iv = new ImageView(ctx);
        iv.setImageResource(R.drawable.ic_chevron_right);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setColorFilter(color);
        return iv;
    }

    /** Clips a view and everything drawn inside it (ripples included) to a rounded rectangle. */
    public static void clipRounded(View view, int radiusPx) {
        view.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View v, Outline outline) {
                outline.setRoundRect(0, 0, v.getWidth(), v.getHeight(), radiusPx);
            }
        });
        view.setClipToOutline(true);
    }

    /** Horizontal inset that card rows cancel out so their press feedback reaches the card edge. */
    public static final int CARD_INSET_DP = 20;

    /** Layout params that stretch a row over the card's horizontal padding. */
    public static LinearLayout.LayoutParams bleedParams(Context ctx) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = -dp(ctx, CARD_INSET_DP);
        lp.rightMargin = -dp(ctx, CARD_INSET_DP);
        return lp;
    }

    public static View addPageHeader(LinearLayout root, String title, String subtitle) {
        Context ctx = root.getContext();

        LinearLayout block = new LinearLayout(ctx);
        block.setOrientation(LinearLayout.VERTICAL);

        TextView titleView = new TextView(ctx);
        titleView.setText(title);
        titleView.setTextSize(36f);
        titleView.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        titleView.setTextColor(textPrimary(ctx));
        titleView.setGravity(Gravity.CENTER);
        titleView.setLetterSpacing(-0.02f);
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tLp.topMargin = dp(ctx, 46);
        block.addView(titleView, tLp);

        if (subtitle != null && !subtitle.isEmpty()) {
            TextView subView = new TextView(ctx);
            subView.setText(subtitle);
            subView.setTextSize(13f);
            subView.setTextColor(textSecondary(ctx));
            subView.setGravity(Gravity.CENTER);
            subView.setLineSpacing(dp(ctx, 2), 1.0f);
            LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            sLp.topMargin = dp(ctx, 5);
            sLp.leftMargin = dp(ctx, 12);
            sLp.rightMargin = dp(ctx, 12);
            sLp.bottomMargin = dp(ctx, 40);
            block.addView(subView, sLp);
        } else {
            tLp.bottomMargin = dp(ctx, 32);
        }
        root.addView(block, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return block;
    }

    /**
     * Sub-page header: an invisible placeholder where the back button sits (the real, always
     * visible button lives in {@link CollapsingBar}) followed by the large title block, which is
     * returned so it can be handed to {@link CollapsingBar#attach}.
     */
    public static View addSubpageHeader(
            LinearLayout parent, String title, String subtitle, View.OnClickListener onBack) {
        Context ctx = parent.getContext();

        View spacer = new View(ctx);
        LinearLayout.LayoutParams navLp = new LinearLayout.LayoutParams(dp(ctx, 44), dp(ctx, 44));
        navLp.topMargin = dp(ctx, 2);
        navLp.bottomMargin = dp(ctx, 22);
        parent.addView(spacer, navLp);

        LinearLayout block = new LinearLayout(ctx);
        block.setOrientation(LinearLayout.VERTICAL);

        TextView titleView = new TextView(ctx);
        titleView.setText(title);
        titleView.setTextSize(30f);
        titleView.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        titleView.setTextColor(textPrimary(ctx));
        titleView.setGravity(Gravity.CENTER);
        titleView.setLetterSpacing(-0.01f);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        block.addView(titleView, titleLp);

        if (subtitle != null && !subtitle.isEmpty()) {
            TextView subView = new TextView(ctx);
            subView.setText(subtitle);
            subView.setTextSize(13f);
            subView.setTextColor(textSecondary(ctx));
            subView.setGravity(Gravity.CENTER);
            subView.setLineSpacing(dp(ctx, 2), 1.0f);
            LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            subLp.topMargin = dp(ctx, 6);
            subLp.leftMargin = dp(ctx, 10);
            subLp.rightMargin = dp(ctx, 10);
            subLp.bottomMargin = dp(ctx, 30);
            block.addView(subView, subLp);
        } else {
            titleLp.bottomMargin = dp(ctx, 30);
        }
        parent.addView(block, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return block;
    }

    /** Round tonal button background with a circular ripple (used for back / header buttons). */
    public static android.graphics.drawable.Drawable circleRipple(Context ctx, int fillColor) {
        int maskColor = isDark(ctx) ? 0x26FFFFFF : 0x1A000000;
        GradientDrawable content = new GradientDrawable();
        content.setShape(GradientDrawable.OVAL);
        content.setColor(fillColor);
        GradientDrawable mask = new GradientDrawable();
        mask.setShape(GradientDrawable.OVAL);
        mask.setColor(Color.WHITE);
        return new RippleDrawable(ColorStateList.valueOf(maskColor), content, mask);
    }

    /**
     * Gradient rounded-square tile holding a white vector glyph, tinted with the dynamic
     * palette. {@code alt} swaps the gradient direction so neighbouring cards differ slightly.
     */
    public static View iconTile(Context ctx, int drawableRes, int sizeDp, boolean alt) {
        FrameLayout tile = new FrameLayout(ctx);
        GradientDrawable g = createRoundedRect(subtleFillColor(ctx),
                dp(ctx, Math.round(sizeDp * 0.32f)));
        tile.setBackground(g);
        ImageView icon = new ImageView(ctx);
        icon.setImageResource(drawableRes);
        icon.setColorFilter(accent(ctx));
        int iconPx = dp(ctx, Math.round(sizeDp * 0.46f));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(iconPx, iconPx, Gravity.CENTER);
        tile.addView(icon, lp);
        return tile;
    }

    /** Light/dark status + navigation bar icon colors for the current theme. */
    public static void applySystemBars(android.app.Activity activity) {
        try {
            android.view.WindowInsetsController c = activity.getWindow().getInsetsController();
            if (c != null) {
                int mask = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                        | android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                c.setSystemBarsAppearance(isDark(activity) ? 0 : mask, mask);
            }
        } catch (Throwable ignored) {
        }
    }

    public static LinearLayout createCard(LinearLayout parent, String headerTitle) {
        Context ctx = parent.getContext();
        if (headerTitle != null && !headerTitle.isEmpty()) {
            TextView header = sectionTitle(ctx, headerTitle);
            LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            hLp.setMargins(0, dp(ctx, 6), 0, 0);
            parent.addView(header, hLp);
        }

        // Flat, borderless MIUI/One UI-style surface card - no stroke, no hairline, just a
        // tonal fill that sits one step above the background (Material "surfaceContainer").
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable cardBg = createRoundedRect(cardColor(ctx), dp(ctx, 20));
        card.setBackground(cardBg);
        card.setElevation(0f);
        int pad = dp(ctx, 20);
        card.setPadding(pad, 0, pad, 0);
        // Rows bleed over this padding to reach the card edge; don't clip them to it.
        card.setClipToPadding(false);
        clipRounded(card, dp(ctx, 20));
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cLp.setMargins(0, 0, 0, dp(ctx, 14));
        parent.addView(card, cLp);
        return card;
    }

    public static TextView sectionTitle(Context ctx, String value) {
        TextView header = new TextView(ctx);
        header.setText(value.toUpperCase(java.util.Locale.US));
        header.setTextSize(11.5f);
        header.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        header.setTextColor(textSecondary(ctx));
        header.setLetterSpacing(0.09f);
        header.setPadding(dp(ctx, 6), dp(ctx, 12), dp(ctx, 8), dp(ctx, 6));
        return header;
    }

    public static void addDivider(LinearLayout card) {
        Context ctx = card.getContext();
        View line = new View(ctx);
        line.setBackgroundColor(dividerColor(ctx));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(ctx, 1) / 2));
        lp.setMargins(0, dp(ctx, 4), 0, dp(ctx, 4));
        card.addView(line, lp);
    }

    private static void maybeAddDivider(LinearLayout card) {
        if (card.getChildCount() > 0) {
            addDivider(card);
        }
    }

    public static void addNavigationRow(
            LinearLayout card,
            String title,
            String subtitle,
            Supplier<String> badgeSupplier,
            View.OnClickListener onClick) {
        Context ctx = card.getContext();
        maybeAddDivider(card);

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(ctx, CARD_INSET_DP), dp(ctx, 14), dp(ctx, CARD_INSET_DP), dp(ctx, 14));
        row.setBackground(flatRipple(ctx));
        row.setOnClickListener(onClick);

        LinearLayout textCol = new LinearLayout(ctx);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvTitle = new TextView(ctx);
        tvTitle.setText(title);
        tvTitle.setTextSize(17f);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setTextColor(textPrimary(ctx));
        textCol.addView(tvTitle);

        if (subtitle != null && !subtitle.isEmpty()) {
            TextView tvSub = new TextView(ctx);
            tvSub.setText(subtitle);
            tvSub.setTextSize(13.5f);
            tvSub.setTextColor(textSecondary(ctx));
            LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            subLp.setMargins(0, dp(ctx, 2), dp(ctx, 8), 0);
            textCol.addView(tvSub, subLp);
        }
        row.addView(textCol);

        TextView tvBadge = new TextView(ctx);
        tvBadge.setTextSize(13f);
        tvBadge.setTextColor(accent(ctx));
        tvBadge.setTypeface(null, Typeface.BOLD);
        tvBadge.setPadding(dp(ctx, 6), 0, dp(ctx, 6), 0);
        row.addView(tvBadge);

        row.addView(chevron(ctx, textSecondary(ctx)),
                new LinearLayout.LayoutParams(dp(ctx, 22), dp(ctx, 22)));

        Runnable syncBadge = () -> {
            String badge = badgeSupplier != null ? badgeSupplier.get() : "";
            tvBadge.setText(badge);
            tvBadge.setVisibility(badge == null || badge.isEmpty() ? View.GONE : View.VISIBLE);
        };
        syncBadge.run();
        row.getViewTreeObserver().addOnWindowFocusChangeListener(hasFocus -> {
            if (hasFocus) {
                syncBadge.run();
            }
        });
        card.addView(row, bleedParams(ctx));
    }

    public static void addSwitch(
            LinearLayout card,
            SharedPreferences prefs,
            Runnable notifyFn,
            List<Runnable> refreshers,
            String title,
            String subtitle,
            String key,
            boolean def) {
        Context ctx = card.getContext();
        maybeAddDivider(card);

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(ctx, CARD_INSET_DP), dp(ctx, 14), dp(ctx, CARD_INSET_DP), dp(ctx, 14));

        LinearLayout textCol = new LinearLayout(ctx);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView label = new TextView(ctx);
        label.setText(title);
        label.setTextSize(17f);
        label.setTypeface(null, Typeface.BOLD);
        label.setTextColor(textPrimary(ctx));
        textCol.addView(label);

        if (subtitle != null && !subtitle.isEmpty()) {
            TextView sub = new TextView(ctx);
            sub.setText(subtitle);
            sub.setTextSize(13.5f);
            sub.setTextColor(textSecondary(ctx));
            LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            sLp.setMargins(0, dp(ctx, 2), dp(ctx, 10), 0);
            textCol.addView(sub, sLp);
        }
        row.addView(textCol);

        // Real Material 3 switch (track + icon state layer) instead of the old hand-drawn pill.
        MaterialSwitch sw = new MaterialSwitch(ctx);
        styleSwitch(ctx, sw);
        sw.setChecked(prefs.getBoolean(key, def));
        sw.setOnCheckedChangeListener((btn, isChecked) -> {
            prefs.edit().putBoolean(key, isChecked).apply();
            notifyFn.run();
        });
        row.setBackground(flatRipple(ctx));
        row.setOnClickListener(v -> sw.toggle());
        row.addView(sw);
        card.addView(row, bleedParams(ctx));

        refreshers.add(() -> sw.setChecked(prefs.getBoolean(key, def)));
    }

    public static void addSlider(
            LinearLayout card,
            SharedPreferences prefs,
            Runnable notifyFn,
            Runnable onPreviewChange,
            List<Runnable> refreshers,
            String title,
            String subtitle,
            String key,
            int def,
            int min,
            int max,
            String unit) {
        Context ctx = card.getContext();
        maybeAddDivider(card);

        LinearLayout container = new LinearLayout(ctx);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(0, dp(ctx, 14), 0, dp(ctx, 12));

        LinearLayout topRow = new LinearLayout(ctx);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView label = new TextView(ctx);
        label.setText(title);
        label.setTextSize(17f);
        label.setTypeface(null, Typeface.BOLD);
        label.setTextColor(textPrimary(ctx));
        label.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        topRow.addView(label);

        TextView valueLabel = new TextView(ctx);
        valueLabel.setTextSize(14f);
        valueLabel.setTypeface(null, Typeface.BOLD);
        valueLabel.setTextColor(accent(ctx));
        topRow.addView(valueLabel);
        container.addView(topRow);

        if (subtitle != null && !subtitle.isEmpty()) {
            TextView sub = new TextView(ctx);
            sub.setText(subtitle);
            sub.setTextSize(13.5f);
            sub.setTextColor(textSecondary(ctx));
            LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            sLp.setMargins(0, dp(ctx, 2), 0, dp(ctx, 4));
            container.addView(sub, sLp);
        }

        SeekBar seek = new SeekBar(ctx);
        seek.setMin(min);
        seek.setMax(max);
        int initial = clamp(prefs.getInt(key, def), min, max);
        seek.setProgress(initial);
        valueLabel.setText(formatValue(initial, unit));
        seek.setProgressTintList(ColorStateList.valueOf(accent(ctx)));
        seek.setThumbTintList(ColorStateList.valueOf(accent(ctx)));
        LinearLayout.LayoutParams skLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        skLp.setMargins(0, dp(ctx, 4), 0, 0);
        container.addView(seek, skLp);

        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                valueLabel.setText(formatValue(progress, unit));
                if (fromUser) {
                    prefs.edit().putInt(key, progress).apply();
                    notifyFn.run();
                    if (onPreviewChange != null) {
                        onPreviewChange.run();
                    }
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {}

            @Override
            public void onStopTrackingTouch(SeekBar bar) {}
        });

        label.setOnLongClickListener(v -> {
            prefs.edit().putInt(key, def).apply();
            seek.setProgress(def);
            valueLabel.setText(formatValue(def, unit));
            notifyFn.run();
            if (onPreviewChange != null) {
                onPreviewChange.run();
            }
            return true;
        });

        card.addView(container);

        refreshers.add(() -> {
            int val = clamp(prefs.getInt(key, def), min, max);
            seek.setProgress(val);
            valueLabel.setText(formatValue(val, unit));
        });
    }

    public static void addSegmentedSelector(
            LinearLayout card,
            SharedPreferences prefs,
            Runnable notifyFn,
            Runnable onPreviewChange,
            List<Runnable> refreshers,
            String title,
            String key,
            int def,
            String[] labels) {
        Context ctx = card.getContext();
        maybeAddDivider(card);

        LinearLayout container = new LinearLayout(ctx);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(0, dp(ctx, 14), 0, dp(ctx, 12));

        TextView tvTitle = new TextView(ctx);
        tvTitle.setText(title);
        tvTitle.setTextSize(17f);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setTextColor(textPrimary(ctx));
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tLp.setMargins(0, 0, 0, dp(ctx, 8));
        container.addView(tvTitle, tLp);

        final int initialSel = clamp(prefs.getInt(key, def), 0, labels.length - 1);
        SlidingSegmentedControl track = new SlidingSegmentedControl(ctx, labels,
                subtleFillColor(ctx), accent(ctx), MaterialYouPalette.onPrimary(ctx),
                textSecondary(ctx), 13.5f, 14, initialSel, idx -> {
                    prefs.edit().putInt(key, idx).apply();
                    notifyFn.run();
                    if (onPreviewChange != null) {
                        onPreviewChange.run();
                    }
                });
        container.addView(track, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        card.addView(container);

        refreshers.add(() -> track.setSelected(
                clamp(prefs.getInt(key, def), 0, labels.length - 1), true));
    }

    private static String formatValue(int val, String unit) {
        return unit != null && !unit.isEmpty() ? val + " " + unit : String.valueOf(val);
    }

    private static int clamp(int val, int min, int max) {
        return Math.max(min, Math.min(max, val));
    }
}
