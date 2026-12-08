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
import android.content.SharedPreferences;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import androidx.appcompat.app.AppCompatActivity;
import java.util.ArrayList;
import java.util.List;

/**
 * Dedicated configuration screen for the CherryPick Icons 0.3.20-dev (CPI) App Genie
 * and ba31k iOS 27 v1.5.2 app opening & closing transition engines on Samsung One UI 9.
 */
public class GenieAnimationActivity extends AppCompatActivity {

    private final List<Runnable> refreshers = new ArrayList<>();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private SharedPreferences prefs;
    private Runnable notifyRunnable;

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
                    View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                            | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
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
            v.setPadding(
                    baseH + sb.left,
                    baseTop + sb.top,
                    baseH + sb.right,
                    baseBottom + sb.bottom);
            return insets;
        });
        scroll.addView(root);

        final View collapsingHeader = SettingsUiHelper.addSubpageHeader(
                root,
                getString(R.string.l_cpi_genie_app_animation),
                getString(R.string.l_cherrypick_icons_0_3_20_dev_coupled_3_row_sp),
                v -> finish());

        Runnable scheduleNotify = () -> {
            if (notifyRunnable != null) {
                handler.removeCallbacks(notifyRunnable);
            }
            notifyRunnable = notifyImmediate;
            handler.postDelayed(notifyRunnable, 80);
        };

        // 1. CPI 0.3.20-dev Genie Engine Card
        LinearLayout genieCard = SettingsUiHelper.createCard(root, getString(R.string.l_cpi_0_3_20_genie_engine));
        SettingsUiHelper.addSwitch(
                genieCard,
                prefs,
                notifyImmediate,
                refreshers,
                getString(R.string.l_enable_cpi_app_genie),
                getString(R.string.l_coupled_3_row_spring_deformation_pulling_the),
                ModulePrefs.KEY_GENIE_ENABLED,
                ModulePrefs.DEF_GENIE_ENABLED);
        SettingsUiHelper.addSwitch(
                genieCard,
                prefs,
                notifyImmediate,
                refreshers,
                getString(R.string.l_app_opening_genie),
                getString(R.string.l_apply_genie_stretch_and_tilt_when_launching),
                ModulePrefs.KEY_GENIE_OPEN,
                ModulePrefs.DEF_GENIE_OPEN);
        SettingsUiHelper.addSwitch(
                genieCard,
                prefs,
                notifyImmediate,
                refreshers,
                getString(R.string.l_app_closing_genie),
                getString(R.string.l_apply_genie_pinch_and_tilt_when_swiping_up_o),
                ModulePrefs.KEY_GENIE_CLOSE,
                ModulePrefs.DEF_GENIE_CLOSE);
        SettingsUiHelper.addSlider(
                genieCard,
                prefs,
                scheduleNotify,
                null,
                refreshers,
                getString(R.string.l_genie_deformation_strength),
                getString(R.string.l_intensity_of_the_3_row_spring_tilt_horizonta),
                ModulePrefs.KEY_GENIE_STRENGTH,
                ModulePrefs.DEF_GENIE_STRENGTH,
                0,
                200,
                "%");
        SettingsUiHelper.addSwitch(
                genieCard,
                prefs,
                notifyImmediate,
                refreshers,
                getString(R.string.l_droplet_corner_morph),
                getString(R.string.l_inflate_window_and_icon_corners_into_a_liqui),
                ModulePrefs.KEY_GENIE_DROPLET,
                ModulePrefs.DEF_GENIE_DROPLET);
        SettingsUiHelper.addSwitch(
                genieCard,
                prefs,
                notifyImmediate,
                refreshers,
                getString(R.string.l_curved_arc_trajectory),
                getString(R.string.l_follow_cpi_s_non_linear_0_68_0_52_power_curv),
                ModulePrefs.KEY_GENIE_TRAJECTORY,
                ModulePrefs.DEF_GENIE_TRAJECTORY);
        SettingsUiHelper.addSlider(
                genieCard,
                prefs,
                scheduleNotify,
                null,
                refreshers,
                getString(R.string.l_open_response_speed),
                getString(R.string.l_natural_frequency_multiplier_for_app_opening),
                ModulePrefs.KEY_GENIE_OPEN_SPEED,
                ModulePrefs.DEF_GENIE_OPEN_SPEED,
                50,
                160,
                "%");
        SettingsUiHelper.addSlider(
                genieCard,
                prefs,
                scheduleNotify,
                null,
                refreshers,
                getString(R.string.l_close_response_speed),
                getString(R.string.l_natural_frequency_multiplier_for_app_closing),
                ModulePrefs.KEY_GENIE_CLOSE_SPEED,
                ModulePrefs.DEF_GENIE_CLOSE_SPEED,
                50,
                160,
                "%");

        // 2. ba31k iOS 27 v1.5.2 Engine Card
        LinearLayout ba31kCard = SettingsUiHelper.createCard(root, getString(R.string.l_ba31k_ios_27_engine));
        SettingsUiHelper.addSwitch(
                ba31kCard,
                prefs,
                notifyImmediate,
                refreshers,
                getString(R.string.l_use_ba31k_ios_27_engine),
                getString(R.string.l_overrides_cpi_genie_with_ba31k_s_underdamped),
                ModulePrefs.KEY_BA31K_ENABLED,
                ModulePrefs.DEF_BA31K_ENABLED);
        SettingsUiHelper.addSwitch(
                ba31kCard,
                prefs,
                notifyImmediate,
                refreshers,
                getString(R.string.l_ba31k_app_open),
                getString(R.string.l_enable_ba31k_engine_on_app_launch_transition),
                ModulePrefs.KEY_BA31K_OPEN,
                ModulePrefs.DEF_BA31K_OPEN);
        SettingsUiHelper.addSwitch(
                ba31kCard,
                prefs,
                notifyImmediate,
                refreshers,
                getString(R.string.l_ba31k_app_close),
                getString(R.string.l_enable_ba31k_engine_on_app_close_and_swipe_t),
                ModulePrefs.KEY_BA31K_CLOSE,
                ModulePrefs.DEF_BA31K_CLOSE);
        SettingsUiHelper.addSwitch(
                ba31kCard,
                prefs,
                notifyImmediate,
                refreshers,
                getString(R.string.l_ba31k_genie_deformation),
                getString(R.string.l_enable_row_spring_mesh_deformation_in_ba31k),
                ModulePrefs.KEY_BA31K_GENIE,
                ModulePrefs.DEF_BA31K_GENIE);
        SettingsUiHelper.addSlider(
                ba31kCard,
                prefs,
                scheduleNotify,
                null,
                refreshers,
                getString(R.string.l_ba31k_genie_strength),
                getString(R.string.l_row_spring_inset_and_horizontal_shift_gain),
                ModulePrefs.KEY_BA31K_GENIE_STRENGTH,
                ModulePrefs.DEF_BA31K_GENIE_STRENGTH,
                0,
                200,
                "%");
        SettingsUiHelper.addSwitch(
                ba31kCard,
                prefs,
                notifyImmediate,
                refreshers,
                getString(R.string.l_ba31k_droplet_corners),
                getString(R.string.l_enable_phase_based_droplet_corner_rounding_i),
                ModulePrefs.KEY_BA31K_DROPLET,
                ModulePrefs.DEF_BA31K_DROPLET);
        SettingsUiHelper.addSlider(
                ba31kCard,
                prefs,
                scheduleNotify,
                null,
                refreshers,
                getString(R.string.l_ba31k_droplet_strength),
                getString(R.string.l_peak_corner_rounding_inflation_near_the_icon),
                ModulePrefs.KEY_BA31K_DROPLET_STRENGTH,
                ModulePrefs.DEF_BA31K_DROPLET_STRENGTH,
                0,
                100,
                "%");
        SettingsUiHelper.addSwitch(
                ba31kCard,
                prefs,
                notifyImmediate,
                refreshers,
                getString(R.string.l_shape_desktop_blur_backdrop),
                getString(R.string.l_modulate_one_ui_home_s_transition_blur_curve),
                ModulePrefs.KEY_BA31K_APP_BLUR,
                ModulePrefs.DEF_BA31K_APP_BLUR);

        // 3. ba31k Spring Physics Card
        LinearLayout physicsCard = SettingsUiHelper.createCard(root, getString(R.string.l_ba31k_spring_physics));
        SettingsUiHelper.addSlider(
                physicsCard,
                prefs,
                scheduleNotify,
                null,
                refreshers,
                getString(R.string.l_open_speed),
                getString(R.string.l_launch_transition_speed_multiplier),
                ModulePrefs.KEY_BA31K_OPEN_SPEED,
                ModulePrefs.DEF_BA31K_OPEN_SPEED,
                50,
                200,
                "%");
        SettingsUiHelper.addSlider(
                physicsCard,
                prefs,
                scheduleNotify,
                null,
                refreshers,
                getString(R.string.l_close_speed),
                getString(R.string.l_close_transition_speed_multiplier),
                ModulePrefs.KEY_BA31K_CLOSE_SPEED,
                ModulePrefs.DEF_BA31K_CLOSE_SPEED,
                50,
                200,
                "%");
        SettingsUiHelper.addSlider(
                physicsCard,
                prefs,
                scheduleNotify,
                null,
                refreshers,
                getString(R.string.l_global_speed),
                getString(R.string.l_master_speed_scale_across_open_and_close),
                ModulePrefs.KEY_BA31K_SPEED,
                ModulePrefs.DEF_BA31K_SPEED,
                25,
                100,
                "%");
        SettingsUiHelper.addSlider(
                physicsCard,
                prefs,
                scheduleNotify,
                null,
                refreshers,
                getString(R.string.l_duration_scale),
                getString(R.string.l_overall_transition_duration_scale_factor),
                ModulePrefs.KEY_BA31K_DURATION,
                ModulePrefs.DEF_BA31K_DURATION,
                50,
                200,
                "%");
        SettingsUiHelper.addSlider(
                physicsCard,
                prefs,
                scheduleNotify,
                null,
                refreshers,
                getString(R.string.l_swipe_bounce),
                getString(R.string.l_spring_underdamping_bounce_when_swiping_apps),
                ModulePrefs.KEY_BA31K_BOUNCE,
                ModulePrefs.DEF_BA31K_BOUNCE,
                0,
                100,
                "%");
        SettingsUiHelper.addSlider(
                physicsCard,
                prefs,
                scheduleNotify,
                null,
                refreshers,
                getString(R.string.l_spring_stiffness),
                getString(R.string.l_row_spring_stiffness_ratio),
                ModulePrefs.KEY_BA31K_STIFFNESS,
                ModulePrefs.DEF_BA31K_STIFFNESS,
                50,
                200,
                "%");
        SettingsUiHelper.addSlider(
                physicsCard,
                prefs,
                scheduleNotify,
                null,
                refreshers,
                getString(R.string.l_spring_damping),
                getString(R.string.l_row_spring_damping_ratio_88_ios_27_default),
                ModulePrefs.KEY_BA31K_DAMPING,
                ModulePrefs.DEF_BA31K_DAMPING,
                65,
                100,
                "%");
        SettingsUiHelper.addSlider(
                physicsCard,
                prefs,
                scheduleNotify,
                null,
                refreshers,
                getString(R.string.l_initial_velocity),
                getString(R.string.l_initial_row_spring_velocity_boost_on_fresh_l),
                ModulePrefs.KEY_BA31K_INITIAL_VELOCITY,
                ModulePrefs.DEF_BA31K_INITIAL_VELOCITY,
                0,
                200,
                "%");

        Button resetBtn = new Button(this);
        resetBtn.setText(getString(R.string.l_reset_genie_defaults));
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
                getString(R.string.l_cpi_genie_app_animation), v -> finish(), true).getView());

    }


    private void resetDefaults() {
        prefs.edit()
                .putBoolean(ModulePrefs.KEY_GENIE_ENABLED, ModulePrefs.DEF_GENIE_ENABLED)
                .putBoolean(ModulePrefs.KEY_GENIE_OPEN, ModulePrefs.DEF_GENIE_OPEN)
                .putBoolean(ModulePrefs.KEY_GENIE_CLOSE, ModulePrefs.DEF_GENIE_CLOSE)
                .putInt(ModulePrefs.KEY_GENIE_STRENGTH, ModulePrefs.DEF_GENIE_STRENGTH)
                .putBoolean(ModulePrefs.KEY_GENIE_DROPLET, ModulePrefs.DEF_GENIE_DROPLET)
                .putBoolean(ModulePrefs.KEY_GENIE_TRAJECTORY, ModulePrefs.DEF_GENIE_TRAJECTORY)
                .putInt(ModulePrefs.KEY_GENIE_OPEN_SPEED, ModulePrefs.DEF_GENIE_OPEN_SPEED)
                .putInt(ModulePrefs.KEY_GENIE_CLOSE_SPEED, ModulePrefs.DEF_GENIE_CLOSE_SPEED)
                .putBoolean(ModulePrefs.KEY_BA31K_ENABLED, ModulePrefs.DEF_BA31K_ENABLED)
                .putBoolean(ModulePrefs.KEY_BA31K_OPEN, ModulePrefs.DEF_BA31K_OPEN)
                .putBoolean(ModulePrefs.KEY_BA31K_CLOSE, ModulePrefs.DEF_BA31K_CLOSE)
                .putBoolean(ModulePrefs.KEY_BA31K_GENIE, ModulePrefs.DEF_BA31K_GENIE)
                .putBoolean(ModulePrefs.KEY_BA31K_DROPLET, ModulePrefs.DEF_BA31K_DROPLET)
                .putBoolean(ModulePrefs.KEY_BA31K_APP_BLUR, ModulePrefs.DEF_BA31K_APP_BLUR)
                .putInt(ModulePrefs.KEY_BA31K_OPEN_SPEED, ModulePrefs.DEF_BA31K_OPEN_SPEED)
                .putInt(ModulePrefs.KEY_BA31K_CLOSE_SPEED, ModulePrefs.DEF_BA31K_CLOSE_SPEED)
                .putInt(ModulePrefs.KEY_BA31K_GENIE_STRENGTH, ModulePrefs.DEF_BA31K_GENIE_STRENGTH)
                .putInt(
                        ModulePrefs.KEY_BA31K_DROPLET_STRENGTH,
                        ModulePrefs.DEF_BA31K_DROPLET_STRENGTH)
                .putInt(ModulePrefs.KEY_BA31K_BOUNCE, ModulePrefs.DEF_BA31K_BOUNCE)
                .putInt(ModulePrefs.KEY_BA31K_SPEED, ModulePrefs.DEF_BA31K_SPEED)
                .putInt(ModulePrefs.KEY_BA31K_STIFFNESS, ModulePrefs.DEF_BA31K_STIFFNESS)
                .putInt(ModulePrefs.KEY_BA31K_DAMPING, ModulePrefs.DEF_BA31K_DAMPING)
                .putInt(
                        ModulePrefs.KEY_BA31K_INITIAL_VELOCITY,
                        ModulePrefs.DEF_BA31K_INITIAL_VELOCITY)
                .putInt(ModulePrefs.KEY_BA31K_DURATION, ModulePrefs.DEF_BA31K_DURATION)
                .apply();
        for (Runnable r : refreshers) {
            r.run();
        }
        notifyImmediate.run();
    }

    @Override
    protected void onDestroy() {
        if (notifyRunnable != null) {
            handler.removeCallbacks(notifyRunnable);
        }
        super.onDestroy();
    }
}
