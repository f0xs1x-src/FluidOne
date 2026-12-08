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

import io.github.f0xs1x.fluidone.R;
import android.animation.ValueAnimator;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.animation.Interpolator;
import android.view.animation.LinearInterpolator;
import android.view.animation.PathInterpolator;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import io.github.f0xs1x.fluidone.xposed.genie.CpiSpringInterpolator;
import java.util.ArrayList;
import java.util.List;

/**
 * Dedicated control page for Home screen icons ({@code ContentsAnimator}) and
 * wallpaper zoom ({@code WallpaperAnimator}) synchronized with App Open &amp; Close.
 */
public class HomeWallpaperAnimActivity extends AppCompatActivity {

    private final List<Runnable> refreshers = new ArrayList<>();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private SharedPreferences prefs;
    private Runnable notifyRunnable;
    private ValueAnimator previewAnim;

    private FrameLayout previewStage;
    private View wallpaperLayer;
    private LinearLayout iconsGridLayer;
    private View appCardLayer;
    private View anchorIconView;
    private TextView previewStatus;
    private boolean previewAppOpened;

    private final Runnable notifyImmediate =
            () -> getContentResolver().notifyChange(SettingsProvider.URI, null);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }
        prefs = ModulePrefs.openStore(this);
        boolean dark = SettingsUiHelper.isDark(this);
        getWindow().setStatusBarColor(SettingsUiHelper.bgColor(this));
        getWindow().setNavigationBarColor(SettingsUiHelper.bgColor(this));
        if (!dark) {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        }

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(SettingsUiHelper.bgColor(this));
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int baseH = SettingsUiHelper.dp(this, 18);
        int baseTop = SettingsUiHelper.dp(this, 8);
        int baseBottom = SettingsUiHelper.dp(this, 28);
        root.setPadding(baseH, baseTop, baseH, baseBottom);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            Insets sb = insets.getInsets(WindowInsets.Type.systemBars());
            v.setPadding(baseH + sb.left, baseTop + sb.top, baseH + sb.right, baseBottom + sb.bottom);
            return insets;
        });
        scroll.addView(root);

        final View collapsingHeader = SettingsUiHelper.addSubpageHeader(
                root,
                getString(R.string.l_home_icons_wallpaper),
                getString(R.string.l_animate_home_screen_icons_and_wallpaper_zoom),
                v -> finish());

        buildPreviewCard(root);

        Runnable scheduleNotify = () -> {
            if (notifyRunnable != null) {
                handler.removeCallbacks(notifyRunnable);
            }
            notifyRunnable = notifyImmediate;
            handler.postDelayed(notifyRunnable, 80);
        };

        // Sync & Curve Card
        LinearLayout syncCard = SettingsUiHelper.createCard(root, getString(R.string.l_sync_motion_curve));
        SettingsUiHelper.addSwitch(
                syncCard,
                prefs,
                () -> {
                    notifyImmediate.run();
                    updatePreviewStatus();
                },
                refreshers,
                getString(R.string.l_enable_icons_wallpaper_animation),
                getString(R.string.l_drive_home_icons_and_wallpaper_zoom_alongsid),
                ModulePrefs.KEY_HOME_WP_SYNC_ENABLED,
                ModulePrefs.DEF_HOME_WP_SYNC_ENABLED);
        SettingsUiHelper.addSwitch(
                syncCard,
                prefs,
                () -> {
                    notifyImmediate.run();
                    updatePreviewStatus();
                },
                refreshers,
                getString(R.string.l_sync_curve_timing_with_app_animation),
                getString(R.string.l_match_the_exact_cpi_genie_ba31k_spring_curve),
                ModulePrefs.KEY_HOME_WP_SYNC_SPRING,
                ModulePrefs.DEF_HOME_WP_SYNC_SPRING);
        SettingsUiHelper.addSegmentedSelector(
                syncCard,
                prefs,
                notifyImmediate,
                () -> playPreview(!previewAppOpened),
                refreshers,
                getString(R.string.l_manual_motion_curve_when_sync_is_off),
                ModulePrefs.KEY_HOME_WP_CURVE_MODE,
                ModulePrefs.DEF_HOME_WP_CURVE_MODE,
                new String[] {getString(R.string.l_spring), getString(R.string.l_smooth), getString(R.string.l_snappy)});

        // Home Screen Icons Card
        LinearLayout iconsCard = SettingsUiHelper.createCard(root, getString(R.string.l_home_screen_icons));
        SettingsUiHelper.addSwitch(
                iconsCard,
                prefs,
                () -> {
                    notifyImmediate.run();
                    updatePreviewStatus();
                },
                refreshers,
                getString(R.string.l_animate_home_icons),
                getString(R.string.l_zoom_and_shift_home_workspace_icons_during_a),
                ModulePrefs.KEY_HOME_ICON_ANIM_ENABLED,
                ModulePrefs.DEF_HOME_ICON_ANIM_ENABLED);
        SettingsUiHelper.addSwitch(
                iconsCard,
                prefs,
                notifyImmediate,
                refreshers,
                getString(R.string.l_animate_on_app_open),
                getString(R.string.l_scale_workspace_icons_as_the_app_expands),
                ModulePrefs.KEY_HOME_ICON_ANIM_OPEN,
                ModulePrefs.DEF_HOME_ICON_ANIM_OPEN);
        SettingsUiHelper.addSwitch(
                iconsCard,
                prefs,
                notifyImmediate,
                refreshers,
                getString(R.string.l_animate_on_app_close),
                getString(R.string.l_return_workspace_icons_smoothly_as_the_app_c),
                ModulePrefs.KEY_HOME_ICON_ANIM_CLOSE,
                ModulePrefs.DEF_HOME_ICON_ANIM_CLOSE);
        SettingsUiHelper.addSlider(
                iconsCard,
                prefs,
                scheduleNotify,
                () -> {
                    updatePreviewStatus();
                    playPreview(true);
                },
                refreshers,
                getString(R.string.l_icons_scale),
                getString(R.string.l_below_100_zooms_icons_back_into_depth_above),
                ModulePrefs.KEY_HOME_ICON_SCALE,
                ModulePrefs.DEF_HOME_ICON_SCALE,
                70,
                125,
                "%");
        SettingsUiHelper.addSlider(
                iconsCard,
                prefs,
                scheduleNotify,
                () -> playPreview(true),
                refreshers,
                getString(R.string.l_vertical_parallax_shift),
                getString(R.string.l_vertical_translation_applied_to_home_icons_d),
                ModulePrefs.KEY_HOME_ICON_TRANSLATION,
                ModulePrefs.DEF_HOME_ICON_TRANSLATION,
                -100,
                100,
                "px");
        SettingsUiHelper.addSlider(
                iconsCard,
                prefs,
                scheduleNotify,
                null,
                refreshers,
                getString(R.string.l_icons_open_duration_manual),
                getString(R.string.l_used_when_sync_curve_timing_is_disabled),
                ModulePrefs.KEY_HOME_ICON_OPEN_DURATION,
                ModulePrefs.DEF_HOME_ICON_OPEN_DURATION,
                150,
                900,
                "ms");
        SettingsUiHelper.addSlider(
                iconsCard,
                prefs,
                scheduleNotify,
                null,
                refreshers,
                getString(R.string.l_icons_close_duration_manual),
                getString(R.string.l_used_when_sync_curve_timing_is_disabled),
                ModulePrefs.KEY_HOME_ICON_CLOSE_DURATION,
                ModulePrefs.DEF_HOME_ICON_CLOSE_DURATION,
                150,
                900,
                "ms");

        // Wallpaper Zoom Card
        LinearLayout wpCard = SettingsUiHelper.createCard(root, getString(R.string.l_wallpaper_zoom));
        SettingsUiHelper.addSwitch(
                wpCard,
                prefs,
                () -> {
                    notifyImmediate.run();
                    updatePreviewStatus();
                },
                refreshers,
                getString(R.string.l_animate_wallpaper),
                getString(R.string.l_apply_smooth_depth_zoom_to_the_home_wallpape),
                ModulePrefs.KEY_WALLPAPER_ANIM_ENABLED,
                ModulePrefs.DEF_WALLPAPER_ANIM_ENABLED);
        SettingsUiHelper.addSwitch(
                wpCard,
                prefs,
                notifyImmediate,
                refreshers,
                getString(R.string.l_zoom_on_app_open),
                getString(R.string.l_zoom_wallpaper_when_opening_an_app_from_home),
                ModulePrefs.KEY_WALLPAPER_ANIM_OPEN,
                ModulePrefs.DEF_WALLPAPER_ANIM_OPEN);
        SettingsUiHelper.addSwitch(
                wpCard,
                prefs,
                notifyImmediate,
                refreshers,
                getString(R.string.l_zoom_on_app_close),
                getString(R.string.l_ease_wallpaper_back_to_100_when_closing_an_a),
                ModulePrefs.KEY_WALLPAPER_ANIM_CLOSE,
                ModulePrefs.DEF_WALLPAPER_ANIM_CLOSE);
        SettingsUiHelper.addSlider(
                wpCard,
                prefs,
                scheduleNotify,
                () -> {
                    updatePreviewStatus();
                    playPreview(true);
                },
                refreshers,
                getString(R.string.l_wallpaper_zoom_scale),
                getString(R.string.l_target_wallpaper_zoom_level_while_an_app_ope),
                ModulePrefs.KEY_WALLPAPER_ZOOM_SCALE,
                ModulePrefs.DEF_WALLPAPER_ZOOM_SCALE,
                100,
                145,
                "%");
        SettingsUiHelper.addSlider(
                wpCard,
                prefs,
                scheduleNotify,
                null,
                refreshers,
                getString(R.string.l_wallpaper_open_duration_manual),
                getString(R.string.l_used_when_sync_curve_timing_is_disabled),
                ModulePrefs.KEY_WALLPAPER_OPEN_DURATION,
                ModulePrefs.DEF_WALLPAPER_OPEN_DURATION,
                150,
                1000,
                "ms");
        SettingsUiHelper.addSlider(
                wpCard,
                prefs,
                scheduleNotify,
                null,
                refreshers,
                getString(R.string.l_wallpaper_close_duration_manual),
                getString(R.string.l_used_when_sync_curve_timing_is_disabled),
                ModulePrefs.KEY_WALLPAPER_CLOSE_DURATION,
                ModulePrefs.DEF_WALLPAPER_CLOSE_DURATION,
                150,
                1000,
                "ms");

        // Reset Button
        Button resetBtn = new Button(this);
        resetBtn.setText(getString(R.string.l_reset_icons_wallpaper_defaults));
        resetBtn.setAllCaps(false);
        resetBtn.setTextSize(15f);
        resetBtn.setTypeface(null, Typeface.BOLD);
        resetBtn.setTextColor(SettingsUiHelper.destructive(this));
        resetBtn.setStateListAnimator(null);
        resetBtn.setBackground(SettingsUiHelper.roundedRipple(
                this, SettingsUiHelper.cardColor(this), SettingsUiHelper.dp(this, 18)));
        resetBtn.setPadding(0, SettingsUiHelper.dp(this, 14), 0, SettingsUiHelper.dp(this, 14));
        resetBtn.setOnClickListener(v -> resetDefaults());
        LinearLayout.LayoutParams resetLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        resetLp.setMargins(0, SettingsUiHelper.dp(this, 4), 0, SettingsUiHelper.dp(this, 12));
        root.addView(resetBtn, resetLp);

        setContentView(CollapsingBar.attach(this, scroll, collapsingHeader,
                getString(R.string.l_home_icons_wallpaper), v -> finish(), true).getView());
        updatePreviewStatus();

    }


    private void buildPreviewCard(LinearLayout root) {
        LinearLayout card = SettingsUiHelper.createCard(root, getString(R.string.l_live_preview));
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        int pad = SettingsUiHelper.dp(this, 14);
        card.setPadding(pad, pad, pad, pad);

        int stageW = SettingsUiHelper.dp(this, 152);
        int stageH = SettingsUiHelper.dp(this, 272);

        previewStage = new FrameLayout(this);
        previewStage.setClipToOutline(true);
        previewStage.setClipChildren(true);
        GradientDrawable frameBg = SettingsUiHelper.createRoundedRect(
                0xFF10131C, SettingsUiHelper.dp(this, 24));
        frameBg.setStroke(SettingsUiHelper.dp(this, 2), SettingsUiHelper.dividerColor(this));
        previewStage.setBackground(frameBg);
        previewStage.setOnClickListener(v -> playPreview(!previewAppOpened));
        LinearLayout.LayoutParams stageLp = new LinearLayout.LayoutParams(stageW, stageH);
        stageLp.gravity = Gravity.CENTER_HORIZONTAL;
        card.addView(previewStage, stageLp);

        // Layer 1: Wallpaper gradient with subtle radial glow
        wallpaperLayer = new View(this);
        GradientDrawable wpBg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[] {0xFF1D4E89, 0xFF5A3E9E, 0xFF0E1B33});
        wallpaperLayer.setBackground(wpBg);
        previewStage.addView(
                wallpaperLayer,
                new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT));

        // Layer 2: Mini 4x3 Home Screen Icons grid
        iconsGridLayer = new LinearLayout(this);
        iconsGridLayer.setOrientation(LinearLayout.VERTICAL);
        iconsGridLayer.setGravity(Gravity.CENTER);
        int gridPad = SettingsUiHelper.dp(this, 14);
        iconsGridLayer.setPadding(gridPad, SettingsUiHelper.dp(this, 26), gridPad, gridPad);

        int[] iconColors = {
            0xFF34C759, 0xFF0A84FF, 0xFFFF9F0A, 0xFFFF375F,
            0xFF5E5CE6, 0xFF64D2FF, 0xFFFFD60A, 0xFFBF5AF2,
            0xFFFF6961, 0xFF30D158, 0xFF0A84FF, 0xFFAC8E68
        };
        int iconSize = SettingsUiHelper.dp(this, 24);
        int iconGap = SettingsUiHelper.dp(this, 7);
        int idx = 0;
        for (int r = 0; r < 3; r++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rLp.setMargins(0, iconGap, 0, iconGap);
            for (int c = 0; c < 4; c++) {
                View icon = new View(this);
                icon.setBackground(SettingsUiHelper.createRoundedRect(
                        iconColors[idx % iconColors.length], SettingsUiHelper.dp(this, 7)));
                LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams(iconSize, iconSize);
                iLp.setMargins(iconGap / 2, 0, iconGap / 2, 0);
                row.addView(icon, iLp);
                if (r == 1 && c == 1) {
                    anchorIconView = icon;
                }
                idx++;
            }
            iconsGridLayer.addView(row, rLp);
        }
        previewStage.addView(
                iconsGridLayer,
                new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT));

        // Layer 3: Expanding / closing mini App Card
        appCardLayer = new View(this);
        GradientDrawable appBg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[] {SettingsUiHelper.accent(this), MaterialYouPalette.tertiary(this)});
        appBg.setCornerRadius(SettingsUiHelper.dp(this, 18));
        appCardLayer.setBackground(appBg);
        appCardLayer.setAlpha(0f);
        appCardLayer.setVisibility(View.INVISIBLE);
        previewStage.addView(
                appCardLayer,
                new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT));

        // Open / Close action buttons
        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams btnRowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        btnRowLp.setMargins(0, SettingsUiHelper.dp(this, 12), 0, SettingsUiHelper.dp(this, 4));

        Button openBtn = createActionButton(getString(R.string.l_test_open), v -> playPreview(true));
        Button closeBtn = createActionButton(getString(R.string.l_test_close), v -> playPreview(false));

        LinearLayout.LayoutParams bLp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        bLp1.setMarginEnd(SettingsUiHelper.dp(this, 6));
        LinearLayout.LayoutParams bLp2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        bLp2.setMarginStart(SettingsUiHelper.dp(this, 6));
        btnRow.addView(openBtn, bLp1);
        btnRow.addView(closeBtn, bLp2);
        card.addView(btnRow, btnRowLp);

        previewStatus = new TextView(this);
        previewStatus.setTextSize(12f);
        previewStatus.setTextColor(SettingsUiHelper.textSecondary(this));
        previewStatus.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        stLp.setMargins(0, SettingsUiHelper.dp(this, 6), 0, 0);
        card.addView(previewStatus, stLp);
    }

    private Button createActionButton(String label, View.OnClickListener onClick) {
        Button btn = new Button(this);
        btn.setText(label);
        btn.setAllCaps(false);
        btn.setTextSize(13.5f);
        btn.setTypeface(null, Typeface.BOLD);
        btn.setTextColor(Color.WHITE);
        btn.setStateListAnimator(null);
        btn.setMinHeight(0);
        btn.setMinimumHeight(0);
        btn.setPadding(
                SettingsUiHelper.dp(this, 10),
                SettingsUiHelper.dp(this, 9),
                SettingsUiHelper.dp(this, 10),
                SettingsUiHelper.dp(this, 9));
        btn.setBackground(SettingsUiHelper.roundedRipple(
                this, SettingsUiHelper.accent(this), SettingsUiHelper.dp(this, 12)));
        btn.setOnClickListener(onClick);
        return btn;
    }

    private void updatePreviewStatus() {
        if (previewStatus == null) {
            return;
        }
        boolean master = prefs.getBoolean(
                ModulePrefs.KEY_HOME_WP_SYNC_ENABLED, ModulePrefs.DEF_HOME_WP_SYNC_ENABLED);
        if (!master) {
            previewStatus.setText(getString(R.string.l_disabled_using_stock_one_ui_behavior));
            return;
        }
        boolean sync = prefs.getBoolean(
                ModulePrefs.KEY_HOME_WP_SYNC_SPRING, ModulePrefs.DEF_HOME_WP_SYNC_SPRING);
        boolean icons = prefs.getBoolean(
                ModulePrefs.KEY_HOME_ICON_ANIM_ENABLED, ModulePrefs.DEF_HOME_ICON_ANIM_ENABLED);
        boolean wp = prefs.getBoolean(
                ModulePrefs.KEY_WALLPAPER_ANIM_ENABLED, ModulePrefs.DEF_WALLPAPER_ANIM_ENABLED);
        int iconScale = prefs.getInt(
                ModulePrefs.KEY_HOME_ICON_SCALE, ModulePrefs.DEF_HOME_ICON_SCALE);
        int wpScale = prefs.getInt(
                ModulePrefs.KEY_WALLPAPER_ZOOM_SCALE, ModulePrefs.DEF_WALLPAPER_ZOOM_SCALE);
        String modeStr = sync ? getString(R.string.l_synced_spring) : getString(R.string.l_manual_curve);
        String iconsStr = icons ? getString(R.string.hw_icons_pct, iconScale) : getString(R.string.l_icons_off);
        String wpStr = wp ? getString(R.string.hw_wp_pct, wpScale) : getString(R.string.l_wallpaper_off);
        previewStatus.setText(modeStr + "  ·  " + iconsStr + "  ·  " + wpStr);
    }

    private void playPreview(boolean opening) {
        if (previewStage == null || wallpaperLayer == null || iconsGridLayer == null || appCardLayer == null) {
            return;
        }
        int sw = previewStage.getWidth();
        int sh = previewStage.getHeight();
        if (sw <= 0 || sh <= 0) {
            previewStage.post(() -> playPreview(opening));
            return;
        }
        if (previewAnim != null) {
            previewAnim.cancel();
        }
        previewAppOpened = opening;

        boolean master = prefs.getBoolean(
                ModulePrefs.KEY_HOME_WP_SYNC_ENABLED, ModulePrefs.DEF_HOME_WP_SYNC_ENABLED);
        boolean sync = prefs.getBoolean(
                ModulePrefs.KEY_HOME_WP_SYNC_SPRING, ModulePrefs.DEF_HOME_WP_SYNC_SPRING);
        int curveMode = prefs.getInt(
                ModulePrefs.KEY_HOME_WP_CURVE_MODE, ModulePrefs.DEF_HOME_WP_CURVE_MODE);

        boolean iconsActive = master
                && prefs.getBoolean(ModulePrefs.KEY_HOME_ICON_ANIM_ENABLED, ModulePrefs.DEF_HOME_ICON_ANIM_ENABLED)
                && prefs.getBoolean(
                        opening ? ModulePrefs.KEY_HOME_ICON_ANIM_OPEN : ModulePrefs.KEY_HOME_ICON_ANIM_CLOSE,
                        opening ? ModulePrefs.DEF_HOME_ICON_ANIM_OPEN : ModulePrefs.DEF_HOME_ICON_ANIM_CLOSE);
        boolean wpActive = master
                && prefs.getBoolean(ModulePrefs.KEY_WALLPAPER_ANIM_ENABLED, ModulePrefs.DEF_WALLPAPER_ANIM_ENABLED)
                && prefs.getBoolean(
                        opening ? ModulePrefs.KEY_WALLPAPER_ANIM_OPEN : ModulePrefs.KEY_WALLPAPER_ANIM_CLOSE,
                        opening ? ModulePrefs.DEF_WALLPAPER_ANIM_OPEN : ModulePrefs.DEF_WALLPAPER_ANIM_CLOSE);

        float targetIconScale = iconsActive
                ? clampFloat(prefs.getInt(ModulePrefs.KEY_HOME_ICON_SCALE, ModulePrefs.DEF_HOME_ICON_SCALE) / 100f, 0.70f, 1.25f)
                : 1.0f;
        float targetIconShift = iconsActive
                ? clampFloat(prefs.getInt(ModulePrefs.KEY_HOME_ICON_TRANSLATION, ModulePrefs.DEF_HOME_ICON_TRANSLATION), -100, 100) * 0.25f
                : 0f;
        float targetWpScale = wpActive
                ? clampFloat(prefs.getInt(ModulePrefs.KEY_WALLPAPER_ZOOM_SCALE, ModulePrefs.DEF_WALLPAPER_ZOOM_SCALE) / 100f, 1.0f, 1.45f)
                : 1.0f;

        Interpolator curve;
        long iconDurationMs;
        long wpDurationMs;
        if (sync) {
            CpiSpringInterpolator spring = CpiSpringInterpolator.forCpiGenie(opening ? 0.240 : 0.336);
            curve = spring;
            iconDurationMs = spring.getDurationMs();
            wpDurationMs = iconDurationMs;
        } else {
            if (curveMode == ModulePrefs.HOME_WP_CURVE_SMOOTH) {
                curve = new PathInterpolator(0.22f, 1.0f, 0.36f, 1.0f);
            } else if (curveMode == ModulePrefs.HOME_WP_CURVE_SNAPPY) {
                curve = new PathInterpolator(0.16f, 1.0f, 0.30f, 1.0f);
            } else {
                curve = CpiSpringInterpolator.forCpiGenie(0.28);
            }
            iconDurationMs = Math.max(150L, prefs.getInt(
                    opening ? ModulePrefs.KEY_HOME_ICON_OPEN_DURATION : ModulePrefs.KEY_HOME_ICON_CLOSE_DURATION,
                    opening ? ModulePrefs.DEF_HOME_ICON_OPEN_DURATION : ModulePrefs.DEF_HOME_ICON_CLOSE_DURATION));
            wpDurationMs = Math.max(150L, prefs.getInt(
                    opening ? ModulePrefs.KEY_WALLPAPER_OPEN_DURATION : ModulePrefs.KEY_WALLPAPER_CLOSE_DURATION,
                    opening ? ModulePrefs.DEF_WALLPAPER_OPEN_DURATION : ModulePrefs.DEF_WALLPAPER_CLOSE_DURATION));
        }
        final long totalDurationMs = Math.max(150L, Math.max(iconDurationMs, wpDurationMs));
        final float iconDurRatio = totalDurationMs / (float) Math.max(1L, iconDurationMs);
        final float wpDurRatio = totalDurationMs / (float) Math.max(1L, wpDurationMs);

        // Compute anchor icon center inside previewStage
        float anchorCx = sw * 0.40f;
        float anchorCy = sh * 0.48f;
        if (anchorIconView != null && anchorIconView.getWidth() > 0) {
            int[] stageLoc = new int[2];
            int[] iconLoc = new int[2];
            previewStage.getLocationInWindow(stageLoc);
            anchorIconView.getLocationInWindow(iconLoc);
            anchorCx = (iconLoc[0] - stageLoc[0]) + (anchorIconView.getWidth() * 0.5f);
            anchorCy = (iconLoc[1] - stageLoc[1]) + (anchorIconView.getHeight() * 0.5f);
        }
        final float startPivotX = anchorCx - (sw * 0.5f);
        final float startPivotY = anchorCy - (sh * 0.5f);

        appCardLayer.setVisibility(View.VISIBLE);
        wallpaperLayer.setPivotX(sw * 0.5f);
        wallpaperLayer.setPivotY(sh * 0.5f);
        iconsGridLayer.setPivotX(sw * 0.5f);
        iconsGridLayer.setPivotY(sh * 0.5f);
        appCardLayer.setPivotX(sw * 0.5f);
        appCardLayer.setPivotY(sh * 0.5f);

        previewAnim = ValueAnimator.ofFloat(0f, 1f);
        previewAnim.setDuration(totalDurationMs);
        previewAnim.setInterpolator(new LinearInterpolator());
        previewAnim.addUpdateListener(anim -> {
            float raw = (float) anim.getAnimatedValue();
            float pIcon = curve.getInterpolation(clampFloat(raw * iconDurRatio, 0f, 1f));
            float pWp = curve.getInterpolation(clampFloat(raw * wpDurRatio, 0f, 1f));
            float iconOpenFrac = opening ? pIcon : (1f - pIcon);
            float wpOpenFrac = opening ? pWp : (1f - pWp);

            // Wallpaper scale
            float wpS = 1f + ((targetWpScale - 1f) * wpOpenFrac);
            wallpaperLayer.setScaleX(wpS);
            wallpaperLayer.setScaleY(wpS);

            // Icons scale + vertical parallax
            float icS = 1f + ((targetIconScale - 1f) * iconOpenFrac);
            iconsGridLayer.setScaleX(icS);
            iconsGridLayer.setScaleY(icS);
            iconsGridLayer.setTranslationY(targetIconShift * iconOpenFrac);

            // App card morph from anchor icon to full preview screen
            float cardScale = 0.16f + (0.84f * iconOpenFrac);
            appCardLayer.setScaleX(cardScale);
            appCardLayer.setScaleY(cardScale);
            appCardLayer.setTranslationX(startPivotX * (1f - iconOpenFrac));
            appCardLayer.setTranslationY(startPivotY * (1f - iconOpenFrac));
            float alpha = clampFloat(iconOpenFrac * 3.5f, 0f, 0.88f);
            appCardLayer.setAlpha(alpha);
            if (!opening && raw >= 0.99f) {
                appCardLayer.setVisibility(View.INVISIBLE);
            }
        });
        previewAnim.start();
    }

    private void resetDefaults() {
        prefs.edit()
                .putBoolean(ModulePrefs.KEY_HOME_WP_SYNC_ENABLED, ModulePrefs.DEF_HOME_WP_SYNC_ENABLED)
                .putBoolean(ModulePrefs.KEY_HOME_WP_SYNC_SPRING, ModulePrefs.DEF_HOME_WP_SYNC_SPRING)
                .putInt(ModulePrefs.KEY_HOME_WP_CURVE_MODE, ModulePrefs.DEF_HOME_WP_CURVE_MODE)
                .putBoolean(ModulePrefs.KEY_HOME_ICON_ANIM_ENABLED, ModulePrefs.DEF_HOME_ICON_ANIM_ENABLED)
                .putBoolean(ModulePrefs.KEY_HOME_ICON_ANIM_OPEN, ModulePrefs.DEF_HOME_ICON_ANIM_OPEN)
                .putBoolean(ModulePrefs.KEY_HOME_ICON_ANIM_CLOSE, ModulePrefs.DEF_HOME_ICON_ANIM_CLOSE)
                .putInt(ModulePrefs.KEY_HOME_ICON_SCALE, ModulePrefs.DEF_HOME_ICON_SCALE)
                .putInt(ModulePrefs.KEY_HOME_ICON_TRANSLATION, ModulePrefs.DEF_HOME_ICON_TRANSLATION)
                .putInt(ModulePrefs.KEY_HOME_ICON_OPEN_DURATION, ModulePrefs.DEF_HOME_ICON_OPEN_DURATION)
                .putInt(ModulePrefs.KEY_HOME_ICON_CLOSE_DURATION, ModulePrefs.DEF_HOME_ICON_CLOSE_DURATION)
                .putBoolean(ModulePrefs.KEY_WALLPAPER_ANIM_ENABLED, ModulePrefs.DEF_WALLPAPER_ANIM_ENABLED)
                .putBoolean(ModulePrefs.KEY_WALLPAPER_ANIM_OPEN, ModulePrefs.DEF_WALLPAPER_ANIM_OPEN)
                .putBoolean(ModulePrefs.KEY_WALLPAPER_ANIM_CLOSE, ModulePrefs.DEF_WALLPAPER_ANIM_CLOSE)
                .putInt(ModulePrefs.KEY_WALLPAPER_ZOOM_SCALE, ModulePrefs.DEF_WALLPAPER_ZOOM_SCALE)
                .putInt(ModulePrefs.KEY_WALLPAPER_OPEN_DURATION, ModulePrefs.DEF_WALLPAPER_OPEN_DURATION)
                .putInt(ModulePrefs.KEY_WALLPAPER_CLOSE_DURATION, ModulePrefs.DEF_WALLPAPER_CLOSE_DURATION)
                .apply();
        for (Runnable r : refreshers) {
            r.run();
        }
        notifyImmediate.run();
        updatePreviewStatus();
        playPreview(true);
    }

    private static float clampFloat(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }

    @Override
    protected void onDestroy() {
        if (notifyRunnable != null) {
            handler.removeCallbacks(notifyRunnable);
        }
        if (previewAnim != null) {
            previewAnim.cancel();
        }
        super.onDestroy();
    }
}
