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
import android.view.animation.PathInterpolator;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import java.util.ArrayList;
import java.util.List;

/** Dedicated configuration page for exiting apps that have no Home screen icon. */
public class NoTargetCloseActivity extends AppCompatActivity {

    private final List<Runnable> refreshers = new ArrayList<>();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private SharedPreferences prefs;
    private Runnable notifyRunnable;
    private ValueAnimator previewAnim;

    private FrameLayout previewStage;
    private View targetGuide;
    private View previewWindow;
    private TextView previewHint;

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
                getString(R.string.l_exit_without_home_icon),
                getString(R.string.l_controls_the_close_transition_when_leaving_a),
                v -> finish());

        buildPreviewCard(root);

        Runnable scheduleNotify = () -> {
            if (notifyRunnable != null) {
                handler.removeCallbacks(notifyRunnable);
            }
            notifyRunnable = notifyImmediate;
            handler.postDelayed(notifyRunnable, 80);
        };

        LinearLayout modeCard = SettingsUiHelper.createCard(root, getString(R.string.l_behavior));
        SettingsUiHelper.addSwitch(
                modeCard,
                prefs,
                () -> {
                    notifyImmediate.run();
                    updateTargetGuide(false);
                },
                refreshers,
                getString(R.string.l_shrink_to_center_on_exit),
                getString(R.string.l_replace_one_ui_s_shallow_fade_with_a_smooth),
                ModulePrefs.KEY_NO_TARGET_ENABLED,
                ModulePrefs.DEF_NO_TARGET_ENABLED);

        LinearLayout geomCard = SettingsUiHelper.createCard(root, getString(R.string.l_target_geometry));
        SettingsUiHelper.addSegmentedSelector(
                geomCard,
                prefs,
                notifyImmediate,
                () -> updateTargetGuide(true),
                refreshers,
                getString(R.string.l_end_shape),
                ModulePrefs.KEY_NO_TARGET_ASPECT_MODE,
                ModulePrefs.DEF_NO_TARGET_ASPECT_MODE,
                new String[] {getString(R.string.l_screen_ratio), getString(R.string.l_square_card)});
        SettingsUiHelper.addSlider(
                geomCard,
                prefs,
                scheduleNotify,
                () -> updateTargetGuide(true),
                refreshers,
                getString(R.string.l_end_scale),
                getString(R.string.l_target_size_relative_to_screen_width_at_scre),
                ModulePrefs.KEY_NO_TARGET_END_SCALE,
                ModulePrefs.DEF_NO_TARGET_END_SCALE,
                1,
                95,
                "%");
        SettingsUiHelper.addSlider(
                geomCard,
                prefs,
                scheduleNotify,
                () -> updateTargetGuide(true),
                refreshers,
                getString(R.string.l_center_y_position),
                getString(R.string.l_50_places_the_shrinking_window_at_the_exact),
                ModulePrefs.KEY_NO_TARGET_CENTER_Y,
                ModulePrefs.DEF_NO_TARGET_CENTER_Y,
                30,
                70,
                "%");
        SettingsUiHelper.addSlider(
                geomCard,
                prefs,
                scheduleNotify,
                () -> updateTargetGuide(true),
                refreshers,
                getString(R.string.l_corner_rounding),
                getString(R.string.l_visual_corner_radius_reached_as_the_window_p),
                ModulePrefs.KEY_NO_TARGET_CORNER_DP,
                ModulePrefs.DEF_NO_TARGET_CORNER_DP,
                12,
                64,
                "dp");

        LinearLayout motionCard = SettingsUiHelper.createCard(root, getString(R.string.l_fade_motion));
        SettingsUiHelper.addSlider(
                motionCard,
                prefs,
                scheduleNotify,
                this::playPreview,
                refreshers,
                getString(R.string.l_animation_duration),
                getString(R.string.l_controls_both_button_exit_duration_and_gestu),
                ModulePrefs.KEY_NO_TARGET_DURATION_MS,
                ModulePrefs.DEF_NO_TARGET_DURATION_MS,
                180,
                700,
                "ms");
        SettingsUiHelper.addSlider(
                motionCard,
                prefs,
                scheduleNotify,
                this::playPreview,
                refreshers,
                getString(R.string.l_fade_start_delay),
                getString(R.string.l_keep_the_app_opaque_during_the_initial_pull),
                ModulePrefs.KEY_NO_TARGET_FADE_START,
                ModulePrefs.DEF_NO_TARGET_FADE_START,
                0,
                65,
                "%");
        SettingsUiHelper.addSlider(
                motionCard,
                prefs,
                scheduleNotify,
                this::playPreview,
                refreshers,
                getString(R.string.l_fade_complete_at),
                getString(R.string.l_point_along_the_curve_where_the_window_reach),
                ModulePrefs.KEY_NO_TARGET_FADE_END,
                ModulePrefs.DEF_NO_TARGET_FADE_END,
                55,
                100,
                "%");

        Button resetBtn = new Button(this);
        resetBtn.setText(getString(R.string.l_reset_exit_defaults));
        resetBtn.setAllCaps(false);
        resetBtn.setTextSize(15f);
        resetBtn.setTypeface(null, Typeface.BOLD);
        resetBtn.setTextColor(SettingsUiHelper.destructive(this));
        resetBtn.setBackground(SettingsUiHelper.roundedRipple(
                this, SettingsUiHelper.cardColor(this), SettingsUiHelper.dp(this, 18)));
        resetBtn.setStateListAnimator(null);
        resetBtn.setPadding(0, SettingsUiHelper.dp(this, 13), 0, SettingsUiHelper.dp(this, 13));
        resetBtn.setOnClickListener(v -> resetDefaults());
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rLp.setMargins(0, SettingsUiHelper.dp(this, 4), 0, 0);
        root.addView(resetBtn, rLp);

        setContentView(CollapsingBar.attach(this, scroll, collapsingHeader,
                getString(R.string.l_exit_without_home_icon), v -> finish(), true).getView());
        previewStage.post(() -> updateTargetGuide(false));

    }


    private void buildPreviewCard(LinearLayout root) {
        LinearLayout card = SettingsUiHelper.createCard(root, getString(R.string.l_live_preview));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, SettingsUiHelper.dp(this, 6), 0, SettingsUiHelper.dp(this, 6));

        previewStage = new FrameLayout(this);
        GradientDrawable wall = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[] {
                        SettingsUiHelper.accent(this),
                        MaterialYouPalette.tertiary(this),
                        MaterialYouPalette.onPrimaryContainer(this)
                });
        wall.setCornerRadius(SettingsUiHelper.dp(this, 16));
        previewStage.setBackground(wall);
        previewStage.setClipToOutline(true);
        previewStage.setOnClickListener(v -> playPreview());
        int stageW = SettingsUiHelper.dp(this, 88);
        int stageH = SettingsUiHelper.dp(this, 152);
        row.addView(previewStage, new LinearLayout.LayoutParams(stageW, stageH));

        targetGuide = new View(this);
        GradientDrawable guideBg = new GradientDrawable();
        guideBg.setColor(0x18FFFFFF);
        guideBg.setStroke(SettingsUiHelper.dp(this, 1), 0xAAFFFFFF,
                SettingsUiHelper.dp(this, 4), SettingsUiHelper.dp(this, 3));
        targetGuide.setBackground(guideBg);
        previewStage.addView(targetGuide);

        previewWindow = new View(this);
        GradientDrawable winBg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[] {0xFFFFFFFF, 0xFFE8EEF7});
        winBg.setCornerRadius(SettingsUiHelper.dp(this, 16));
        previewWindow.setBackground(winBg);
        previewWindow.setAlpha(0f);
        previewStage.addView(previewWindow, new FrameLayout.LayoutParams(stageW, stageH));

        LinearLayout rightCol = new LinearLayout(this);
        rightCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams rightLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        rightLp.setMargins(SettingsUiHelper.dp(this, 16), 0, 0, 0);

        TextView desc = new TextView(this);
        desc.setText(getString(R.string.l_centered_shrink_preview));
        desc.setTextSize(15.5f);
        desc.setTypeface(null, Typeface.BOLD);
        desc.setTextColor(SettingsUiHelper.textPrimary(this));
        rightCol.addView(desc);

        previewHint = new TextView(this);
        previewHint.setTextSize(12.5f);
        previewHint.setTextColor(SettingsUiHelper.textSecondary(this));
        previewHint.setLineSpacing(SettingsUiHelper.dp(this, 2), 1.0f);
        LinearLayout.LayoutParams hintLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hintLp.setMargins(0, SettingsUiHelper.dp(this, 4), 0, SettingsUiHelper.dp(this, 12));
        rightCol.addView(previewHint, hintLp);

        Button playBtn = new Button(this);
        playBtn.setText(getString(R.string.l_play_preview));
        playBtn.setAllCaps(false);
        playBtn.setTextSize(13.5f);
        playBtn.setTypeface(null, Typeface.BOLD);
        playBtn.setTextColor(Color.WHITE);
        playBtn.setStateListAnimator(null);
        playBtn.setBackground(SettingsUiHelper.roundedRipple(
                this, SettingsUiHelper.accent(this), SettingsUiHelper.dp(this, 12)));
        playBtn.setPadding(
                SettingsUiHelper.dp(this, 16), SettingsUiHelper.dp(this, 8),
                SettingsUiHelper.dp(this, 16), SettingsUiHelper.dp(this, 8));
        playBtn.setOnClickListener(v -> playPreview());
        rightCol.addView(playBtn, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        row.addView(rightCol, rightLp);
        card.addView(row);
    }

    private void updateTargetGuide(boolean replay) {
        if (previewStage == null || targetGuide == null) {
            return;
        }
        int sw = previewStage.getWidth();
        int sh = previewStage.getHeight();
        if (sw <= 0 || sh <= 0) {
            return;
        }

        boolean enabled = prefs.getBoolean(
                ModulePrefs.KEY_NO_TARGET_ENABLED, ModulePrefs.DEF_NO_TARGET_ENABLED);
        int aspect = prefs.getInt(
                ModulePrefs.KEY_NO_TARGET_ASPECT_MODE, ModulePrefs.DEF_NO_TARGET_ASPECT_MODE);
        int scalePct = prefs.getInt(
                ModulePrefs.KEY_NO_TARGET_END_SCALE, ModulePrefs.DEF_NO_TARGET_END_SCALE);
        int centerYPct = prefs.getInt(
                ModulePrefs.KEY_NO_TARGET_CENTER_Y, ModulePrefs.DEF_NO_TARGET_CENTER_Y);
        int cornerDp = prefs.getInt(
                ModulePrefs.KEY_NO_TARGET_CORNER_DP, ModulePrefs.DEF_NO_TARGET_CORNER_DP);

        float scale = clampFloat(scalePct / 100f, 0.01f, 0.95f);
        float cyFrac = clampFloat(centerYPct / 100f, 0.30f, 0.70f);
        int tw = Math.max(2, Math.round(sw * scale));
        int th = aspect == ModulePrefs.NO_TARGET_ASPECT_SQUARE
                ? tw
                : Math.max(2, Math.round(sh * scale));
        int left = (sw - tw) / 2;
        int top = Math.round((sh * cyFrac) - (th / 2f));

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(tw, th);
        lp.leftMargin = left;
        lp.topMargin = top;
        targetGuide.setLayoutParams(lp);
        if (targetGuide.getBackground() instanceof GradientDrawable gd) {
            float previewRadius = Math.min(Math.min(tw, th) * 0.5f, SettingsUiHelper.dp(this, Math.round(cornerDp * 0.35f)));
            gd.setCornerRadius(previewRadius);
        }
        targetGuide.setAlpha(enabled ? 1f : 0.35f);

        previewHint.setText(enabled
                ? String.format(getString(R.string.l_shrinks_to_d_s_at_d_y_fades_d_d),
                        scalePct,
                        aspect == ModulePrefs.NO_TARGET_ASPECT_SQUARE
                                ? getString(R.string.shape_square)
                                : getString(R.string.shape_ratio),
                        centerYPct,
                        prefs.getInt(ModulePrefs.KEY_NO_TARGET_FADE_START, ModulePrefs.DEF_NO_TARGET_FADE_START),
                        prefs.getInt(ModulePrefs.KEY_NO_TARGET_FADE_END, ModulePrefs.DEF_NO_TARGET_FADE_END))
                : getString(R.string.l_disabled_using_stock_one_ui_exit));

        if (replay) {
            playPreview();
        }
    }

    private void playPreview() {
        if (previewStage == null || previewWindow == null) {
            return;
        }
        int sw = previewStage.getWidth();
        int sh = previewStage.getHeight();
        if (sw <= 0 || sh <= 0) {
            return;
        }
        if (previewAnim != null) {
            previewAnim.cancel();
        }

        boolean enabled = prefs.getBoolean(
                ModulePrefs.KEY_NO_TARGET_ENABLED, ModulePrefs.DEF_NO_TARGET_ENABLED);
        int aspect = prefs.getInt(
                ModulePrefs.KEY_NO_TARGET_ASPECT_MODE, ModulePrefs.DEF_NO_TARGET_ASPECT_MODE);
        float endScale = enabled
                ? clampFloat(prefs.getInt(ModulePrefs.KEY_NO_TARGET_END_SCALE,
                        ModulePrefs.DEF_NO_TARGET_END_SCALE) / 100f, 0.01f, 0.95f)
                : 0.50f;
        float cyFrac = enabled
                ? clampFloat(prefs.getInt(ModulePrefs.KEY_NO_TARGET_CENTER_Y,
                        ModulePrefs.DEF_NO_TARGET_CENTER_Y) / 100f, 0.30f, 0.70f)
                : 0.50f;
        int duration = enabled
                ? prefs.getInt(ModulePrefs.KEY_NO_TARGET_DURATION_MS,
                        ModulePrefs.DEF_NO_TARGET_DURATION_MS)
                : 350;
        float fadeStart = enabled
                ? prefs.getInt(ModulePrefs.KEY_NO_TARGET_FADE_START,
                        ModulePrefs.DEF_NO_TARGET_FADE_START) / 100f
                : 0.0f;
        float fadeEnd = enabled
                ? Math.max(fadeStart + 0.12f,
                        prefs.getInt(ModulePrefs.KEY_NO_TARGET_FADE_END,
                                ModulePrefs.DEF_NO_TARGET_FADE_END) / 100f)
                : 0.55f;
        float startRad = SettingsUiHelper.dp(this, 16);
        float targetRad = SettingsUiHelper.dp(this, Math.round(
                (enabled ? prefs.getInt(ModulePrefs.KEY_NO_TARGET_CORNER_DP,
                        ModulePrefs.DEF_NO_TARGET_CORNER_DP) : 20) * 0.35f));

        int endW = Math.max(2, Math.round(sw * endScale));
        int endH = (enabled && aspect == ModulePrefs.NO_TARGET_ASPECT_SQUARE)
                ? endW
                : Math.max(2, Math.round(sh * endScale));
        float endLeft = (sw - endW) / 2f;
        float endTop = (sh * cyFrac) - (endH / 2f);

        PathInterpolator moveInterp = enabled
                ? new PathInterpolator(0.22f, 0.88f, 0.30f, 1f)
                : new PathInterpolator(0.33f, 0f, 0.1f, 1f);
        previewAnim = ValueAnimator.ofFloat(0f, 1f);
        previewAnim.setDuration(Math.max(150, duration));
        previewAnim.setInterpolator(new android.view.animation.LinearInterpolator());
        previewAnim.addUpdateListener(anim -> {
            float t = (float) anim.getAnimatedValue();
            float p = moveInterp.getInterpolation(t);
            int curW = Math.max(2, Math.round(sw + ((endW - sw) * p)));
            int curH = Math.max(2, Math.round(sh + ((endH - sh) * p)));
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) previewWindow.getLayoutParams();
            lp.width = curW;
            lp.height = curH;
            lp.leftMargin = Math.round(endLeft * p);
            lp.topMargin = Math.round(endTop * p);
            previewWindow.setLayoutParams(lp);

            float u = clampFloat((t - fadeStart) / Math.max(0.10f, fadeEnd - fadeStart), 0f, 1f);
            float smooth = u * u * (3f - (2f * u));
            previewWindow.setAlpha(1f - smooth);

            if (previewWindow.getBackground() instanceof GradientDrawable gd) {
                float r = Math.min(Math.min(curW, curH) * 0.5f, startRad + ((targetRad - startRad) * p));
                gd.setCornerRadius(r);
            }
        });
        previewAnim.start();
    }

    private void resetDefaults() {
        prefs.edit()
                .putBoolean(ModulePrefs.KEY_NO_TARGET_ENABLED, ModulePrefs.DEF_NO_TARGET_ENABLED)
                .putInt(ModulePrefs.KEY_NO_TARGET_ASPECT_MODE, ModulePrefs.DEF_NO_TARGET_ASPECT_MODE)
                .putInt(ModulePrefs.KEY_NO_TARGET_END_SCALE, ModulePrefs.DEF_NO_TARGET_END_SCALE)
                .putInt(ModulePrefs.KEY_NO_TARGET_CENTER_Y, ModulePrefs.DEF_NO_TARGET_CENTER_Y)
                .putInt(ModulePrefs.KEY_NO_TARGET_DURATION_MS, ModulePrefs.DEF_NO_TARGET_DURATION_MS)
                .putInt(ModulePrefs.KEY_NO_TARGET_FADE_START, ModulePrefs.DEF_NO_TARGET_FADE_START)
                .putInt(ModulePrefs.KEY_NO_TARGET_FADE_END, ModulePrefs.DEF_NO_TARGET_FADE_END)
                .putInt(ModulePrefs.KEY_NO_TARGET_CORNER_DP, ModulePrefs.DEF_NO_TARGET_CORNER_DP)
                .apply();
        for (Runnable r : refreshers) {
            r.run();
        }
        notifyImmediate.run();
        updateTargetGuide(true);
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
