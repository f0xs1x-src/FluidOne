/*
 * FluidOne - Xposed module for One UI animations
 * Copyright (C) 2026 Orvex
 * Copyright (C) 2026 Orvex Studio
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

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.hardware.display.DisplayManager;
import android.transition.AutoTransition;
import android.transition.TransitionManager;
import android.view.Display;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import io.github.f0xs1x.fluidone.R;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Content of the Launcher Settings screen: a master switch card followed by collapsible
 * category cards (icon tile, title, summary; only one open at a time). It only builds views;
 * {@link LauncherSettingsActivity} provides the scroll container and the top bar.
 */
final class LauncherSettingsPage {

    private interface ValueFormatter {
        String format(int value);
    }

    private static final class Section {
        final LinearLayout card;
        final LinearLayout body;
        final ImageView chevron;
        boolean expanded;

        Section(LinearLayout card, LinearLayout body, ImageView chevron) {
            this.card = card;
            this.body = body;
            this.chevron = chevron;
        }
    }

    private final Activity activity;
    private final ScrollView scrollHost;
    private final SharedPreferences prefs;
    private final List<Runnable> refreshers = new ArrayList<>();
    private final List<Section> sections = new ArrayList<>();
    private final LinearLayout content;
    private final LinearLayout list;
    private SharedPreferences.OnSharedPreferenceChangeListener notifier;

    private final int cardColor;
    private final int highColor;
    private final int textColor;
    private final int subColor;
    private final int accent;
    private final int onAccent;
    private final int chipColor;
    private final int onChip;

    /** @param scrollHost the ScrollView that contains {@link #getView()}; used to scroll a
     *                    freshly opened category into view (may be null). */
    LauncherSettingsPage(Activity activity, ScrollView scrollHost) {
        this.activity = activity;
        this.scrollHost = scrollHost;
        this.prefs = ModulePrefs.openStore(activity);
        this.cardColor = MaterialYouPalette.surfaceContainer(activity);
        this.highColor = MaterialYouPalette.surfaceContainerHigh(activity);
        this.textColor = MaterialYouPalette.onSurface(activity);
        this.subColor = MaterialYouPalette.onSurfaceVariant(activity);
        this.accent = MaterialYouPalette.primary(activity);
        this.onAccent = MaterialYouPalette.onPrimary(activity);
        this.chipColor = MaterialYouPalette.primaryContainer(activity);
        this.onChip = MaterialYouPalette.onPrimaryContainer(activity);

        this.notifier = (p, key) -> notifyHooks();
        this.prefs.registerOnSharedPreferenceChangeListener(this.notifier);

        this.content = new LinearLayout(activity);
        this.content.setOrientation(LinearLayout.VERTICAL);

        addMasterCard();

        this.list = new LinearLayout(activity);
        this.list.setOrientation(LinearLayout.VERTICAL);
        content.addView(list, new LinearLayout.LayoutParams(-1, -2));

        buildLockScreenSection();
        buildOpenAppSection();
        buildTransitionsSection();
        buildStabilitySection();
        buildFramePacingSection();
        buildExitSection();
        addResetButton();

        refresh();
    }

    View getView() {
        return content;
    }

    void refresh() {
        for (Runnable r : refreshers) {
            r.run();
        }
    }

    void destroy() {
        prefs.unregisterOnSharedPreferenceChangeListener(notifier);
    }

    // ------------------------------------------------------------------ sections

    private void addMasterCard() {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(18), dp(18), dp(20), dp(18));
        row.setBackground(SettingsUiHelper.roundedRipple(activity, cardColor, dp(20)));

        LinearLayout col = new LinearLayout(activity);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(0, 0, dp(10), 0);
        col.addView(label(activity.getString(R.string.enable_module_hooks), 18, textColor, true));
        TextView hint = label(activity.getString(R.string.l_master_switch_for_every_fluidone_hook), 13, subColor, false);
        hint.setPadding(0, dp(3), 0, 0);
        col.addView(hint);
        row.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));

        MaterialSwitch sw = new MaterialSwitch(activity);
        SettingsUiHelper.styleSwitch(activity, sw);
        bindSwitch(sw, ModulePrefs.KEY_ENABLED, ModulePrefs.DEF_ENABLED);
        row.setOnClickListener(v -> sw.toggle());
        row.addView(sw);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(12);
        content.addView(row, lp);
    }

    private void buildLockScreenSection() {
        LinearLayout b = addSection(activity.getString(R.string.ui_sec_lock),
                activity.getString(R.string.ui_sec_lock_sub),
                R.drawable.ic_lock, false);
        addSwitch(b, activity.getString(R.string.l_enable_home_screen_fly_in), null,
                ModulePrefs.KEY_UNLOCK_ENABLED, ModulePrefs.DEF_UNLOCK_ENABLED);
        addSwitch(b, activity.getString(R.string.l_animate_dock_hotseat_search_bar), null,
                ModulePrefs.KEY_UNLOCK_INCLUDE_DOCK, ModulePrefs.DEF_UNLOCK_INCLUDE_DOCK);
        addSegmented(b, activity.getString(R.string.l_wave_direction_mode),
                ModulePrefs.KEY_UNLOCK_DIRECTION, ModulePrefs.DEF_UNLOCK_DIRECTION,
                new String[] {activity.getString(R.string.l_center_radial), activity.getString(R.string.l_bottom_up), activity.getString(R.string.l_top_down)});
        addSlider(b, activity.getString(R.string.l_duration), activity.getString(R.string.l_settling_time_for_icons_and_widgets),
                ModulePrefs.KEY_UNLOCK_DURATION, 150, 1000, 10, ModulePrefs.DEF_UNLOCK_DURATION,
                v -> v + " ms");
        addSlider(b, activity.getString(R.string.l_start_scale), activity.getString(R.string.l_initial_zoom_size_of_icons_and_widgets_flyin),
                ModulePrefs.KEY_UNLOCK_SCALE, 110, 300, 5, ModulePrefs.DEF_UNLOCK_SCALE,
                v -> String.format(Locale.US, "%.2f\u00D7", v / 100.0f));
        addSlider(b, activity.getString(R.string.l_3d_radial_spread), activity.getString(R.string.l_how_far_outward_from_the_focal_center_items),
                ModulePrefs.KEY_UNLOCK_SPREAD, 0, 200, 5, ModulePrefs.DEF_UNLOCK_SPREAD,
                v -> v + "%");
        addSlider(b, activity.getString(R.string.l_wave_stagger), activity.getString(R.string.l_delay_between_center_icons_and_outer_rings),
                ModulePrefs.KEY_UNLOCK_STAGGER, 0, 100, 2, ModulePrefs.DEF_UNLOCK_STAGGER,
                v -> v + " ms");
        addSlider(b, activity.getString(R.string.l_widget_extra_delay),
                activity.getString(R.string.l_extra_delay_so_large_2_2_widgets_fly_in_afte),
                ModulePrefs.KEY_UNLOCK_WIDGET_DELAY, 0, 160, 5,
                ModulePrefs.DEF_UNLOCK_WIDGET_DELAY, v -> v + " ms");
        addSlider(b, activity.getString(R.string.l_spring_bounciness),
                activity.getString(R.string.l_overshoot_amount_12_matches_smooth_ios_video),
                ModulePrefs.KEY_UNLOCK_BOUNCE, 0, 100, 2, ModulePrefs.DEF_UNLOCK_BOUNCE,
                v -> v + "%");
        addSlider(b, activity.getString(R.string.l_fade_in_speed), activity.getString(R.string.l_how_quickly_items_become_fully_opaque_during),
                ModulePrefs.KEY_UNLOCK_FADE, 50, 400, 10, ModulePrefs.DEF_UNLOCK_FADE,
                v -> v + "%");
        addSlider(b, activity.getString(R.string.l_focal_center_x), activity.getString(R.string.l_horizontal_origin_of_the_radial_wave_50_cent),
                ModulePrefs.KEY_UNLOCK_ANCHOR_X, 0, 100, 2, ModulePrefs.DEF_UNLOCK_ANCHOR_X,
                v -> v + "%");
        addSlider(b, activity.getString(R.string.l_focal_center_y), activity.getString(R.string.l_vertical_origin_of_the_radial_wave_52_icon_g),
                ModulePrefs.KEY_UNLOCK_ANCHOR_Y, 0, 100, 2, ModulePrefs.DEF_UNLOCK_ANCHOR_Y,
                v -> v + "%");
    }

    private void buildOpenAppSection() {
        LinearLayout b = addSection(activity.getString(R.string.ui_sec_unlock),
                activity.getString(R.string.ui_sec_unlock_sub),
                R.drawable.ic_zoom, true);
        addSwitch(b, activity.getString(R.string.l_enable_open_app_zoom), null,
                ModulePrefs.KEY_APP_UNLOCK_ENABLED, ModulePrefs.DEF_APP_UNLOCK_ENABLED);
        addSlider(b, activity.getString(R.string.l_app_start_scale),
                activity.getString(R.string.l_initial_zoom_size_when_unlocking_directly_in),
                ModulePrefs.KEY_APP_ZOOM_SCALE, 100, 160, 1, ModulePrefs.DEF_APP_ZOOM_SCALE,
                v -> v + "%");
        addSlider(b, activity.getString(R.string.l_app_zoom_duration), activity.getString(R.string.l_duration_of_the_open_app_zoom_transition),
                ModulePrefs.KEY_APP_ZOOM_DURATION, 150, 800, 10,
                ModulePrefs.DEF_APP_ZOOM_DURATION, v -> v + " ms");
    }

    private void buildTransitionsSection() {
        LinearLayout b = addSection(activity.getString(R.string.ui_sec_app),
                activity.getString(R.string.ui_sec_app_sub),
                R.drawable.ic_nav_genie, false);
        SettingsUiHelper.addNavigationRow(b, activity.getString(R.string.l_cpi_genie_ba31k_app_motion),
                activity.getString(R.string.l_cherrypick_0_3_20_coupled_3_row_genie_deform),
                () -> ModuleSummaries.genie(activity, prefs),
                v -> activity.startActivity(new Intent(activity, GenieAnimationActivity.class)));
        SettingsUiHelper.addNavigationRow(b, activity.getString(R.string.l_home_icons_wallpaper),
                activity.getString(R.string.l_sync_home_screen_icons_and_wallpaper_zoom_wi),
                () -> ModuleSummaries.homeWallpaper(activity, prefs),
                v -> activity.startActivity(
                        new Intent(activity, HomeWallpaperAnimActivity.class)));
        addSwitch(b, activity.getString(R.string.l_eliminate_transparency_ghosting), null,
                ModulePrefs.KEY_APP_NO_TRANSPARENCY, ModulePrefs.DEF_APP_NO_TRANSPARENCY);
        addSwitch(b, activity.getString(R.string.l_unified_single_piece_icon_morph),
                activity.getString(R.string.l_applies_with_center_or_top_icon_placement),
                ModulePrefs.KEY_APP_SINGLE_PIECE, ModulePrefs.DEF_APP_SINGLE_PIECE);
        addSegmented(b, activity.getString(R.string.l_icon_animation_placement),
                ModulePrefs.KEY_APP_ICON_FIT_MODE, ModulePrefs.DEF_APP_ICON_FIT_MODE,
                new String[] {activity.getString(R.string.l_default), activity.getString(R.string.l_center), activity.getString(R.string.l_top)});
    }

    private void buildStabilitySection() {
        LinearLayout b = addSection(activity.getString(R.string.ui_sec_stab),
                activity.getString(R.string.ui_sec_stab_sub),
                R.drawable.ic_shield, true);
        addSwitch(b, activity.getString(R.string.l_smooth_retarget_on_interruption), null,
                ModulePrefs.KEY_ANIM_RETARGET, ModulePrefs.DEF_ANIM_RETARGET);
        addSwitch(b, activity.getString(R.string.l_transition_watchdog), null,
                ModulePrefs.KEY_ANIM_WATCHDOG, ModulePrefs.DEF_ANIM_WATCHDOG);
        addSwitch(b, activity.getString(R.string.l_limit_floating_players), null,
                ModulePrefs.KEY_ANIM_PLAYER_CAP, ModulePrefs.DEF_ANIM_PLAYER_CAP);
        addSwitch(b, activity.getString(R.string.l_optimize_blur_pipeline), null,
                ModulePrefs.KEY_ANIM_BLUR_OPT, ModulePrefs.DEF_ANIM_BLUR_OPT);
        addSwitch(b, activity.getString(R.string.l_time_dilation_under_jank), null,
                ModulePrefs.KEY_ANIM_TIME_DILATE, ModulePrefs.DEF_ANIM_TIME_DILATE);
        addSwitch(b, activity.getString(R.string.l_coalesce_spring_updates), null,
                ModulePrefs.KEY_ANIM_SPRING_COALESCE, ModulePrefs.DEF_ANIM_SPRING_COALESCE);
    }

    private void buildFramePacingSection() {
        LinearLayout b = addSection(activity.getString(R.string.ui_sec_frame),
                activity.getString(R.string.ui_sec_frame_sub),
                R.drawable.ic_speed, false);
        TextView info = label(formatDisplaySummary(), 12.5f, accent, true);
        info.setPadding(0, dp(4), 0, dp(4));
        b.addView(info);
        refreshers.add(() -> info.setText(formatDisplaySummary()));
        addSwitch(b, activity.getString(R.string.l_enable_frame_pacing),
                activity.getString(R.string.l_uses_display_vsync_timestamps_to_pace_unlock),
                ModulePrefs.KEY_FRAME_PACING_ENABLED, ModulePrefs.DEF_FRAME_PACING_ENABLED);
        addSwitch(b, activity.getString(R.string.l_frame_pacing_for_165_hz),
                activity.getString(R.string.l_synchronises_sampling_with_even_display_inte),
                ModulePrefs.KEY_HIGH_REFRESH_PACING, ModulePrefs.DEF_HIGH_REFRESH_PACING);
        addSwitch(b, activity.getString(R.string.l_thermal_power_saver_throttling),
                activity.getString(R.string.l_scales_heavy_transition_captures_to_45_fps_i),
                ModulePrefs.KEY_THERMAL_PACING, ModulePrefs.DEF_THERMAL_PACING);
    }

    private void buildExitSection() {
        LinearLayout b = addSection(activity.getString(R.string.ui_sec_exit),
                activity.getString(R.string.ui_sec_exit_sub),
                R.drawable.ic_nav_no_target, true);
        SettingsUiHelper.addNavigationRow(b, activity.getString(R.string.l_center_shrink_fade),
                activity.getString(R.string.l_shrink_app_straight_to_screen_center_with_cu),
                () -> ModuleSummaries.noTarget(activity, prefs),
                v -> activity.startActivity(new Intent(activity, NoTargetCloseActivity.class)));
    }

    private void addResetButton() {
        int destructive = SettingsUiHelper.destructive(activity);
        TextView reset = label(activity.getString(R.string.l_reset_to_video_defaults), 15, destructive, true);
        reset.setGravity(Gravity.CENTER);
        GradientDrawable outline = new GradientDrawable();
        outline.setColor(Color.TRANSPARENT);
        outline.setCornerRadius(dp(26));
        outline.setStroke(dp(1), (0x66 << 24) | (destructive & 0x00FFFFFF));
        reset.setBackground(new android.graphics.drawable.RippleDrawable(
                ColorStateList.valueOf((0x33 << 24) | (destructive & 0x00FFFFFF)), outline, null));
        reset.setClickable(true);
        reset.setOnClickListener(v -> SettingsUiHelper.tintDialog(new MaterialAlertDialogBuilder(activity)
                .setTitle(activity.getString(R.string.l_reset_launcher_settings))
                .setMessage(activity.getString(R.string.l_every_value_on_this_page_returns_to_its_defa))
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(activity.getString(R.string.l_reset), (d, w) -> {
                    prefs.edit().clear().apply();
                    refresh();
                    notifyHooks();
                })
                .show()));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(52));
        lp.topMargin = dp(10);
        content.addView(reset, lp);
    }

    // ------------------------------------------------------------------ accordion

    /** Adds a collapsible category card and returns the body that rows should be added to. */
    private LinearLayout addSection(String title, String subtitle, int iconRes, boolean alt) {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(rounded(cardColor, 20));
        SettingsUiHelper.clipRounded(card, dp(20));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
        clp.bottomMargin = dp(12);
        list.addView(card, clp);

        LinearLayout header = new LinearLayout(activity);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(18), dp(16), dp(18), dp(16));
        header.setBackground(SettingsUiHelper.cardRipple(activity, dp(20), dp(20)));

        LinearLayout col = new LinearLayout(activity);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(0, 0, dp(8), 0);
        col.addView(label(title, 17, textColor, true));
        TextView sub = label(subtitle, 13, subColor, false);
        sub.setPadding(0, dp(2), 0, 0);
        col.addView(sub);
        header.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));

        ImageView chevron = SettingsUiHelper.chevron(activity, subColor);
        header.addView(chevron, new LinearLayout.LayoutParams(dp(24), dp(24)));
        card.addView(header);

        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(20), 0, dp(20), dp(12));
        body.setClipToPadding(false);
        body.setVisibility(View.GONE);
        card.addView(body);

        Section section = new Section(card, body, chevron);
        sections.add(section);
        header.setOnClickListener(v -> toggle(section));
        return body;
    }

    private android.animation.ValueAnimator sectionAnim;

    /**
     * Opens/closes a category with one coordinated animation: the old category collapses while
     * the new one grows (heights, content fade and chevron all driven by the same curve), and
     * the scroll position glides along instead of jumping afterwards.
     */
    private void toggle(Section target) {
        final boolean open = !target.expanded;
        if (sectionAnim != null) {
            sectionAnim.cancel();
        }

        final int n = sections.size();
        final int[] fromH = new int[n];
        final int[] toH = new int[n];
        final float[] fromAlpha = new float[n];
        final float[] toAlpha = new float[n];
        final float[] fromRot = new float[n];
        final float[] toRot = new float[n];
        int targetIndex = sections.indexOf(target);
        int shrinkAbove = 0;

        for (int i = 0; i < n; i++) {
            Section s = sections.get(i);
            boolean willOpen = (s == target) && open;
            boolean visible = s.body.getVisibility() == View.VISIBLE;
            fromH[i] = visible ? s.body.getHeight() : 0;
            fromAlpha[i] = visible ? s.body.getAlpha() : 0f;
            fromRot[i] = s.chevron.getRotation();
            toRot[i] = willOpen ? 90f : 0f;
            toAlpha[i] = willOpen ? 1f : 0f;
            if (willOpen) {
                int w = s.card.getWidth() > 0 ? s.card.getWidth() : list.getWidth();
                s.body.measure(
                        View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
                toH[i] = s.body.getMeasuredHeight();
            } else {
                toH[i] = 0;
            }
            if (i < targetIndex) {
                shrinkAbove += fromH[i];
            }
            s.expanded = willOpen;
            if (willOpen || visible) {
                ViewGroup.LayoutParams lp = s.body.getLayoutParams();
                lp.height = fromH[i];
                s.body.setLayoutParams(lp);
                s.body.setAlpha(fromAlpha[i]);
                s.body.setVisibility(View.VISIBLE);
            }
        }

        // Where should the page end up? Only move when the opened card wouldn't be fully
        // visible, and never push its header under the top bar.
        final int startScroll = scrollHost != null ? scrollHost.getScrollY() : 0;
        int targetScroll = startScroll;
        if (open && scrollHost != null) {
            int barBottom = dp(8);
            android.view.WindowInsets wi = scrollHost.getRootWindowInsets();
            if (wi != null) {
                barBottom += wi.getInsets(android.view.WindowInsets.Type.systemBars()).top
                        + dp(CollapsingBar.BAR_DP);
            } else {
                barBottom += dp(CollapsingBar.BAR_DP);
            }
            int finalTop = content.getTop() + list.getTop() + target.card.getTop() - shrinkAbove;
            int headerH = target.card.getHeight() - target.body.getHeight();
            int finalBottom = finalTop + headerH + toH[targetIndex];
            int viewport = scrollHost.getHeight();
            int visTop = startScroll + barBottom;
            int visBottom = startScroll + viewport - dp(16);
            if (finalTop < visTop) {
                targetScroll = finalTop - barBottom;
            } else if (finalBottom > visBottom) {
                targetScroll = Math.min(finalBottom - (viewport - dp(16)), finalTop - barBottom);
            }
            targetScroll = Math.max(0, targetScroll);
        }
        final int endScroll = targetScroll;

        sectionAnim = android.animation.ValueAnimator.ofFloat(0f, 1f);
        sectionAnim.setDuration(open ? 380 : 300);
        sectionAnim.setInterpolator(new android.view.animation.PathInterpolator(0.2f, 0f, 0f, 1f));
        sectionAnim.addUpdateListener(a -> {
            float t = (float) a.getAnimatedValue();
            for (int i = 0; i < n; i++) {
                Section s = sections.get(i);
                if (s.body.getVisibility() != View.VISIBLE) {
                    continue;
                }
                ViewGroup.LayoutParams lp = s.body.getLayoutParams();
                lp.height = Math.round(fromH[i] + (toH[i] - fromH[i]) * t);
                s.body.setLayoutParams(lp);
                // Content fades with the height instead of vanishing first and growing later.
                float fadeT = toAlpha[i] > fromAlpha[i]
                        ? Math.max(0f, Math.min(1f, (t - 0.1f) / 0.7f))
                        : Math.max(0f, Math.min(1f, t * 1.8f));
                s.body.setAlpha(fromAlpha[i] + (toAlpha[i] - fromAlpha[i]) * fadeT);
                s.chevron.setRotation(fromRot[i] + (toRot[i] - fromRot[i]) * t);
            }
            if (scrollHost != null && endScroll != startScroll) {
                scrollHost.scrollTo(0, Math.round(startScroll + (endScroll - startScroll) * t));
            }
        });
        sectionAnim.addListener(new android.animation.AnimatorListenerAdapter() {
            private boolean cancelled;

            @Override
            public void onAnimationCancel(android.animation.Animator animation) {
                cancelled = true;
            }

            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                if (cancelled) {
                    return;
                }
                for (int i = 0; i < n; i++) {
                    Section s = sections.get(i);
                    ViewGroup.LayoutParams lp = s.body.getLayoutParams();
                    lp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
                    s.body.setLayoutParams(lp);
                    s.body.setAlpha(1f);
                    s.body.setVisibility(s.expanded ? View.VISIBLE : View.GONE);
                    s.chevron.setRotation(s.expanded ? 90f : 0f);
                }
                sectionAnim = null;
            }
        });
        sectionAnim.start();
    }

    // ------------------------------------------------------------------ rows

    private void addDivider(LinearLayout body) {
        if (body.getChildCount() == 0) {
            return;
        }
        View line = new View(activity);
        line.setBackgroundColor(SettingsUiHelper.dividerColor(activity));
        body.addView(line, new LinearLayout.LayoutParams(-1, Math.max(1, dp(1) / 2)));
    }

    private void bindSwitch(MaterialSwitch sw, String key, boolean def) {
        final boolean[] syncing = {false};
        sw.setOnCheckedChangeListener((button, checked) -> {
            if (!syncing[0]) {
                prefs.edit().putBoolean(key, checked).apply();
            }
        });
        refreshers.add(() -> {
            syncing[0] = true;
            sw.setChecked(prefs.getBoolean(key, def));
            syncing[0] = false;
        });
    }

    private void addSwitch(LinearLayout body, String name, String hint, String key, boolean def) {
        addDivider(body);
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(20), dp(12), dp(20), dp(12));
        row.setBackground(SettingsUiHelper.flatRipple(activity));

        LinearLayout col = new LinearLayout(activity);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(label(name, 16, textColor, true));
        if (hint != null && !hint.isEmpty()) {
            TextView h = label(hint, 13, subColor, false);
            h.setPadding(0, dp(3), dp(12), 0);
            col.addView(h);
        }
        row.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));

        MaterialSwitch sw = new MaterialSwitch(activity);
        SettingsUiHelper.styleSwitch(activity, sw);
        bindSwitch(sw, key, def);
        row.setOnClickListener(v -> sw.toggle());
        row.addView(sw);
        body.addView(row, SettingsUiHelper.bleedParams(activity));
    }

    private void addSlider(
            LinearLayout body, String name, String hint, String key,
            int min, int max, int step, int def, ValueFormatter formatter) {
        addDivider(body);
        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, dp(14), 0, dp(6));

        LinearLayout top = new LinearLayout(activity);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(label(name, 16, textColor, true), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView value = label("", 13, onChip, true);
        value.setPadding(dp(10), dp(3), dp(10), dp(3));
        value.setBackground(rounded(chipColor, 100));
        top.addView(value);
        box.addView(top);

        if (hint != null && !hint.isEmpty()) {
            TextView h = label(hint, 13, subColor, false);
            h.setPadding(0, dp(3), 0, 0);
            box.addView(h);
        }

        SeekBar bar = new SeekBar(activity);
        bar.setMax((max - min) / step);
        bar.setProgressTintList(ColorStateList.valueOf(accent));
        bar.setThumbTintList(ColorStateList.valueOf(accent));
        bar.setPadding(dp(6), dp(12), dp(6), dp(2));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int v = min + progress * step;
                value.setText(formatter.format(v));
                if (fromUser) {
                    prefs.edit().putInt(key, v).apply();
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
        // Long-press the value chip to reset just this setting.
        value.setOnLongClickListener(v -> {
            prefs.edit().remove(key).apply();
            refresh();
            return true;
        });
        refreshers.add(() -> {
            int current = prefs.getInt(key, def);
            int clamped = Math.max(min, Math.min(max, current));
            bar.setProgress((clamped - min) / step);
            value.setText(formatter.format(current));
        });
        box.addView(bar);
        body.addView(box);
    }

    private void addSegmented(
            LinearLayout body, String name, String key, int def, String[] labels) {
        addDivider(body);
        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, dp(14), 0, dp(12));
        TextView t = label(name, 16, textColor, true);
        t.setPadding(0, 0, 0, dp(10));
        box.addView(t);

        final SlidingSegmentedControl track = new SlidingSegmentedControl(activity, labels,
                highColor, accent, onAccent, subColor, 13.5f, 16,
                Math.max(0, Math.min(labels.length - 1, prefs.getInt(key, def))),
                mode -> prefs.edit().putInt(key, mode).apply());
        refreshers.add(() -> track.setSelected(
                Math.max(0, Math.min(labels.length - 1, prefs.getInt(key, def))), true));
        box.addView(track, new LinearLayout.LayoutParams(-1, -2));
        body.addView(box);
    }

    // ------------------------------------------------------------------ utils

    private void notifyHooks() {
        try {
            activity.getContentResolver().notifyChange(SettingsProvider.URI, null);
        } catch (Throwable ignored) {
        }
    }

    private String formatDisplaySummary() {
        try {
            DisplayManager dm = activity.getSystemService(DisplayManager.class);
            Display d = dm != null ? dm.getDisplay(Display.DEFAULT_DISPLAY) : null;
            float hz = d != null ? d.getRefreshRate() : 0.0f;
            if (hz >= 1.0f && hz <= 240.0f) {
                return String.format(Locale.US, activity.getString(R.string.l_active_display_0f_hz_2f_ms_frame),
                        hz, 1000.0f / hz);
            }
        } catch (Throwable ignored) {
        }
        return activity.getString(R.string.l_active_display_auto_up_to_120_hz);
    }

    private TextView label(String text, float sp, int color, boolean bold) {
        TextView tv = new TextView(activity);
        tv.setText(text);
        tv.setTextSize(sp);
        tv.setTextColor(color);
        if (bold) {
            tv.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }
        return tv;
    }

    private GradientDrawable rounded(int color, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radiusDp));
        return d;
    }

    private int dp(float v) {
        return Math.round(activity.getResources().getDisplayMetrics().density * v);
    }
}
