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

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager.widget.PagerAdapter;
import androidx.viewpager.widget.ViewPager;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import io.github.f0xs1x.fluidone.R;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Main screen: a full-bleed pager (Home, Settings) with a floating pill navigation that sits
 * above the content. Headers are large and centered, content lives in grouped tonal cards.
 */
public final class MainActivity extends AppCompatActivity {
    private static final String STATE_PAGE = "page";
    /** LSPosed loads the module and the master "Enable module hooks" switch is on. */
    private static final int STATE_ACTIVE = 0;
    private static final int STATE_CHECKING = 1;
    /** No sign that LSPosed is loading the module (popup + red status). */
    private static final int STATE_INACTIVE = 2;
    /** LSPosed loads the module, but the master hook switch is turned off. */
    private static final int STATE_HOOKS_OFF = 3;

    /** Bottom padding reserved for the floating navigation (nav height + margin). */
    private static final int NAV_CLEARANCE_DP = 112;

    private ViewPager pager;
    private ScrollView homeScroll;
    private CollapsingBar homeBar;
    private AppSettingsPage settingsPage;

    private TextView statusText;
    private GradientDrawable statusDotBg;

    private FluidNavBar nav;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        int bg = MaterialYouPalette.background(this);
        getWindow().setBackgroundDrawable(new ColorDrawable(bg));

        final FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(bg);

        homeScroll = buildHomePage();
        settingsPage = new AppSettingsPage(this);
        final View[] pages = {homeBar.getView(), settingsPage.getView()};

        pager = new ViewPager(this);
        pager.setAdapter(new PagerAdapter() {
            @Override
            public int getCount() {
                return pages.length;
            }

            @Override
            public boolean isViewFromObject(View view, Object object) {
                return view == object;
            }

            @Override
            public Object instantiateItem(ViewGroup container, int position) {
                container.addView(pages[position]);
                return pages[position];
            }

            @Override
            public void destroyItem(ViewGroup container, int position, Object object) {
                container.removeView((View) object);
            }
        });
        pager.addOnPageChangeListener(new ViewPager.SimpleOnPageChangeListener() {
            @Override
            public void onPageScrolled(int position, float offset, int offsetPixels) {
                updateTabs(position + offset);
            }
        });
        root.addView(pager, new FrameLayout.LayoutParams(-1, -1));

        nav = buildNav();
        FrameLayout.LayoutParams navLp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        navLp.leftMargin = dp(18);
        navLp.rightMargin = dp(18);
        navLp.bottomMargin = dp(12);
        root.addView(nav, navLp);

        homeScroll.setPadding(0, 0, 0, dp(NAV_CLEARANCE_DP));
        settingsPage.setInsets(0, dp(NAV_CLEARANCE_DP));
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            Insets bars = insets.getInsets(WindowInsets.Type.systemBars());
            homeScroll.setPadding(0, bars.top, 0, dp(NAV_CLEARANCE_DP) + bars.bottom);
            homeBar.setTopInset(bars.top);
            settingsPage.setInsets(bars.top, dp(NAV_CLEARANCE_DP) + bars.bottom);
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) nav.getLayoutParams();
            lp.leftMargin = dp(18) + bars.left;
            lp.rightMargin = dp(18) + bars.right;
            lp.bottomMargin = dp(12) + bars.bottom;
            nav.setLayoutParams(lp);
            return WindowInsets.CONSUMED;
        });

        setContentView(root);
        SettingsUiHelper.applySystemBars(this);

        int startPage = state != null ? state.getInt(STATE_PAGE, 0) : 0;
        pager.setCurrentItem(startPage, false);
        updateTabs(startPage);

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (pager.getCurrentItem() != 0) {
                    pager.setCurrentItem(0, true);
                } else {
                    finish();
                }
            }
        });

        // Verify LSPosed access off the UI thread; popup only if it really isn't active.
        checkModule(true, false);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt(STATE_PAGE, pager.getCurrentItem());
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
        statusHandler.removeCallbacks(statusPoller);
        statusHandler.postDelayed(statusPoller, 1500);
    }

    @Override
    protected void onPause() {
        statusHandler.removeCallbacks(statusPoller);
        super.onPause();
    }

    // ------------------------------------------------------------------ home page

    private ScrollView buildHomePage() {
        ScrollView sv = new ScrollView(this);
        sv.setClipToPadding(false);
        sv.setVerticalScrollBarEnabled(false);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(18), 0, dp(18), 0);
        sv.addView(col);

        View homeHeader = SettingsUiHelper.addPageHeader(col, "FluidOne",
                getString(R.string.ui_tagline));
        homeBar = CollapsingBar.attach(this, sv, homeHeader, "FluidOne", null, false);

        LinearLayout pillRow = new LinearLayout(this);
        pillRow.setOrientation(LinearLayout.HORIZONTAL);
        pillRow.setGravity(Gravity.CENTER);
        pillRow.addView(buildStatusPill());
        LinearLayout.LayoutParams pillLp = new LinearLayout.LayoutParams(-1, -2);
        pillLp.bottomMargin = dp(18);
        col.addView(pillRow, pillLp);

        LinearLayout launcherCard = SettingsUiHelper.createCard(col, null);
        launcherCard.addView(buildLauncherRow(), SettingsUiHelper.bleedParams(this));


        TextView footer = label("FluidOne \u00B7 Material You", 12,
                MaterialYouPalette.onSurfaceVariant(this), false);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(6), 0, dp(4));
        col.addView(footer, new LinearLayout.LayoutParams(-1, -2));

        launcherCard.setAlpha(0f);
        launcherCard.setTranslationY(dp(18));
        launcherCard.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(60)
                .setDuration(380)
                .setInterpolator(new DecelerateInterpolator(1.6f))
                .start();
        return sv;
    }

    private View buildLauncherRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(20), dp(14), dp(20), dp(14));
        row.setBackground(SettingsUiHelper.cardRipple(this, dp(20), dp(20)));
        row.setClickable(true);
        row.setOnClickListener(
                v -> startActivity(new Intent(this, LauncherSettingsActivity.class)));

        row.addView(SettingsUiHelper.iconTile(this, R.drawable.ic_sliders, 48, false),
                new LinearLayout.LayoutParams(dp(48), dp(48)));

        LinearLayout words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        words.setPadding(dp(14), 0, dp(8), 0);
        TextView title = label(getString(R.string.ui_launcher_title), 17,
                MaterialYouPalette.onSurface(this), true);
        words.addView(title, new LinearLayout.LayoutParams(-1, -2));
        TextView sub = label(getString(R.string.ui_launcher_sub), 13,
                MaterialYouPalette.onSurfaceVariant(this), false);
        sub.setPadding(0, dp(2), 0, 0);
        words.addView(sub, new LinearLayout.LayoutParams(-1, -2));
        row.addView(words, new LinearLayout.LayoutParams(0, -2, 1f));

        row.addView(SettingsUiHelper.chevron(this, MaterialYouPalette.onSurfaceVariant(this)),
                new LinearLayout.LayoutParams(dp(22), dp(22)));
        return row;
    }

    private View buildStatusPill() {
        LinearLayout pill = new LinearLayout(this);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setPadding(dp(14), dp(8), dp(16), dp(8));
        // On the light page the "high" tone is almost the page colour, so use the card colour there.
        pill.setBackground(SettingsUiHelper.roundedRipple(this,
                SettingsUiHelper.isDark(this) ? MaterialYouPalette.surfaceContainerHigh(this)
                        : MaterialYouPalette.surfaceContainer(this), dp(100)));

        statusDotBg = new GradientDrawable();
        statusDotBg.setShape(GradientDrawable.OVAL);
        View dot = new View(this);
        dot.setBackground(statusDotBg);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(9), dp(9));
        dotLp.rightMargin = dp(8);
        pill.addView(dot, dotLp);

        statusText = label("", 13, MaterialYouPalette.onSurface(this), true);
        pill.addView(statusText);

        pill.setOnClickListener(v -> {
            int state = computeState();
            if (state == STATE_INACTIVE) {
                LsposedStatusDialog.showAndExit(this, this::refreshStatus);
            } else if (state == STATE_HOOKS_OFF) {
                // LSPosed is fine; the master switch lives in Launcher Settings.
                startActivity(new Intent(this, LauncherSettingsActivity.class));
            } else {
                checkModule(false, true);
            }
        });
        updateStatus(ModuleStatus.isActive(this) ? computeState() : STATE_CHECKING);
        return pill;
    }

    private void updateStatus(int state) {
        if (statusText == null || statusDotBg == null) {
            return;
        }
        switch (state) {
            case STATE_ACTIVE:
                statusDotBg.setColor(MaterialYouPalette.success(this));
                statusText.setText(getString(R.string.ui_status_active));
                break;
            case STATE_HOOKS_OFF:
                statusDotBg.setColor(MaterialYouPalette.warning(this));
                statusText.setText(getString(R.string.ui_status_hooks_off));
                break;
            case STATE_INACTIVE:
                statusDotBg.setColor(MaterialYouPalette.error(this));
                statusText.setText(getString(R.string.ui_status_inactive));
                break;
            default:
                statusDotBg.setColor(MaterialYouPalette.warning(this));
                statusText.setText(getString(R.string.ui_status_checking));
                break;
        }
    }

    /**
     * The real state: no LSPosed access at all, LSPosed present but hooks switched off, or
     * LSPosed present with hooks running.
     */
    private int computeState() {
        if (!ModuleStatus.isActive(this)) {
            return STATE_INACTIVE;
        }
        boolean hooksOn = ModulePrefs.openStore(this)
                .getBoolean(ModulePrefs.KEY_ENABLED, ModulePrefs.DEF_ENABLED);
        return hooksOn ? STATE_ACTIVE : STATE_HOOKS_OFF;
    }

    /** Re-reads the state; once LSPosed access exists the popup goes away by itself. */
    private void refreshStatus() {
        int state = computeState();
        updateStatus(state);
        if (state != STATE_INACTIVE) {
            LsposedStatusDialog.dismissIfShowing();
        }
    }

    private final Runnable statusPoller = new Runnable() {
        @Override
        public void run() {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            refreshStatus();
            statusHandler.postDelayed(this, 1500);
        }
    };
    private final android.os.Handler statusHandler =
            new android.os.Handler(android.os.Looper.getMainLooper());

    // ------------------------------------------------------------------ floating navigation

    private FluidNavBar buildNav() {
        return new FluidNavBar(this, new String[]{getString(R.string.ui_nav_home),
                getString(R.string.ui_nav_settings)},
                new int[]{R.drawable.ic_nav_home, R.drawable.ic_sliders}, pager);
    }

    /** {@code position} is the live pager position (page + scroll offset). */
    private void updateTabs(float position) {
        if (nav != null) {
            nav.setPosition(position);
        }
    }

    private static int blend(int from, int to, float t) {
        int a = Math.round(Color.alpha(from) + (Color.alpha(to) - Color.alpha(from)) * t);
        int r = Math.round(Color.red(from) + (Color.red(to) - Color.red(from)) * t);
        int g = Math.round(Color.green(from) + (Color.green(to) - Color.green(from)) * t);
        int b = Math.round(Color.blue(from) + (Color.blue(to) - Color.blue(from)) * t);
        return Color.argb(a, r, g, b);
    }

    // ------------------------------------------------------------------ module status

    private void checkModule(boolean showPopup, boolean toast) {
        updateStatus(ModuleStatus.isActive(this) ? computeState() : STATE_CHECKING);
        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            // Initialize the module preference file before checking its LSPosed permissions.
            ModulePrefs.openStore(this);
            boolean available = ModuleStatus.isActive(this);
            for (int i = 0; i < 3 && !available; i++) {
                try {
                    Thread.sleep(600);
                } catch (InterruptedException e) {
                    break;
                }
                available = ModuleStatus.isActive(this);
            }
            final boolean ok = available;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                updateStatus(computeState());
                if (toast) {
                    Toast.makeText(this, ok ? getString(R.string.ui_status_active)
                            : getString(R.string.ui_toast_inactive),
                            Toast.LENGTH_SHORT).show();
                }
                if (!ok && showPopup) {
                    LsposedStatusDialog.showAndExit(this, this::refreshStatus);
                }
            });
        });
        executor.shutdown();
    }

    // ------------------------------------------------------------------ utils

    private TextView label(String text, float sp, int color, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(sp);
        tv.setTextColor(color);
        if (bold) {
            tv.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }
        return tv;
    }

    private int dp(float v) {
        return Math.round(getResources().getDisplayMetrics().density * v);
    }
}
