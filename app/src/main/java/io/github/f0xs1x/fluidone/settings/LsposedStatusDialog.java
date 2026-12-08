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
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import io.github.f0xs1x.fluidone.R;

/**
 * Popup shown when the settings app can't confirm that LSPosed is loading the module.
 * Detection itself lives in {@link ModuleStatus}.
 */
public final class LsposedStatusDialog {
    private static final String[] MANAGER_PACKAGES = {
            "org.lsposed.manager", "io.github.lsposed.manager"
    };

    private static Dialog current;

    private LsposedStatusDialog() {}

    /** Closes the popup if it is currently on screen. */
    public static void dismissIfShowing() {
        if (current != null && current.isShowing()) {
            try {
                current.dismiss();
            } catch (RuntimeException ignored) {
            }
        }
    }

    /** True when LSPosed is verifiably loading FluidOne (self hook or hooked-process heartbeat). */
    public static boolean hasLsposedAccess(Activity activity) {
        return ModuleStatus.isActive(activity);
    }

    /** Shows the popup. "Keluar" closes the app, "Cek ulang" re-runs the detection. */
    public static void showAndExit(Activity activity) {
        showAndExit(activity, null);
    }

    /** Same as above; {@code onRecovered} runs when "Cek ulang" finds the module active. */
    public static void showAndExit(Activity activity, Runnable onRecovered) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        if (current != null && current.isShowing()) return;

        Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCancelable(false);
        dialog.setContentView(buildContent(activity, dialog, onRecovered));
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout((int) (activity.getResources().getDisplayMetrics().widthPixels * 0.92f),
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setDimAmount(0.55f);
        }
        current = dialog;
        // While the popup is open, keep checking: as soon as LSPosed access appears (for example
        // after the launcher restarts) the popup closes itself instead of lingering.
        final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
        final Runnable poll = new Runnable() {
            @Override
            public void run() {
                if (!dialog.isShowing()) {
                    return;
                }
                if (ModuleStatus.isActive(activity)) {
                    dialog.dismiss();
                    if (onRecovered != null) onRecovered.run();
                } else {
                    handler.postDelayed(this, 1000);
                }
            }
        };
        dialog.setOnDismissListener(d -> {
            handler.removeCallbacks(poll);
            if (current == dialog) current = null;
        });
        dialog.show();
        handler.postDelayed(poll, 1000);
    }

    private static View buildContent(Activity a, Dialog dialog, Runnable onRecovered) {
        int primary = MaterialYouPalette.primary(a);
        int onPrimary = MaterialYouPalette.onPrimary(a);
        int onSurface = MaterialYouPalette.onSurface(a);
        int onVariant = MaterialYouPalette.onSurfaceVariant(a);
        int warning = MaterialYouPalette.warning(a);

        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setPadding(dp(a, 24), dp(a, 28), dp(a, 24), dp(a, 18));
        card.setBackground(rounded(a, MaterialYouPalette.surfaceContainer(a), 32, 0, 0));

        // Warning badge
        TextView badge = text(a, "!", 30, warning, true);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(rounded(a, withAlpha(warning, 0x26), 100, 2, withAlpha(warning, 0x66)));
        card.addView(badge, new LinearLayout.LayoutParams(dp(a, 68), dp(a, 68)));

        TextView title = text(a, a.getString(R.string.lsposed_missing_title), 21, onSurface, true);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, dp(a, 18), 0, dp(a, 8));
        card.addView(title);

        TextView msg = text(a, a.getString(R.string.lsposed_missing_message), 14, onVariant, false);
        msg.setGravity(Gravity.CENTER);
        msg.setLineSpacing(dp(a, 3), 1f);
        card.addView(msg);

        // Checklist
        LinearLayout steps = new LinearLayout(a);
        steps.setOrientation(LinearLayout.VERTICAL);
        steps.setPadding(dp(a, 16), dp(a, 14), dp(a, 16), dp(a, 14));
        steps.setBackground(rounded(a, MaterialYouPalette.surfaceContainerHigh(a), 20, 0, 0));
        steps.addView(step(a, "1", a.getString(R.string.lsposed_step_enable), primary, onPrimary, onSurface));
        steps.addView(step(a, "2", a.getString(R.string.lsposed_step_scope), primary, onPrimary, onSurface));
        steps.addView(step(a, "3", a.getString(R.string.lsposed_step_restart), primary, onPrimary, onSurface));
        LinearLayout.LayoutParams stepsLp = new LinearLayout.LayoutParams(-1, -2);
        stepsLp.topMargin = dp(a, 18);
        card.addView(steps, stepsLp);

        // Buttons
        TextView open = button(a, a.getString(R.string.lsposed_missing_open_manager), onPrimary, primary, true);
        open.setOnClickListener(v -> openManager(a));
        LinearLayout.LayoutParams openLp = new LinearLayout.LayoutParams(-1, dp(a, 50));
        openLp.topMargin = dp(a, 20);
        card.addView(open, openLp);

        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        TextView recheck = button(a, a.getString(R.string.lsposed_missing_recheck), primary,
                MaterialYouPalette.primaryContainer(a), false);
        recheck.setTextColor(MaterialYouPalette.onPrimaryContainer(a));
        recheck.setOnClickListener(v -> {
            if (ModuleStatus.isActive(a)) {
                dialog.dismiss();
                if (onRecovered != null) onRecovered.run();
                Toast.makeText(a, R.string.floating_nav_status_active, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(a, R.string.floating_nav_status_inactive, Toast.LENGTH_SHORT).show();
            }
        });
        TextView exit = button(a, a.getString(R.string.lsposed_missing_exit), onVariant,
                MaterialYouPalette.surfaceContainerHigh(a), false);
        exit.setOnClickListener(v -> a.finishAffinity());
        LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(0, dp(a, 46), 1f);
        l1.rightMargin = dp(a, 5);
        LinearLayout.LayoutParams l2 = new LinearLayout.LayoutParams(0, dp(a, 46), 1f);
        l2.leftMargin = dp(a, 5);
        row.addView(recheck, l1);
        row.addView(exit, l2);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(-1, -2);
        rowLp.topMargin = dp(a, 10);
        card.addView(row, rowLp);

        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(false);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(card);
        return scroll;
    }

    private static View step(Context c, String n, String label, int bg, int fg, int textColor) {
        LinearLayout r = new LinearLayout(c);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, dp(c, 5), 0, dp(c, 5));
        TextView num = text(c, n, 12, fg, true);
        num.setGravity(Gravity.CENTER);
        num.setBackground(rounded(c, bg, 100, 0, 0));
        r.addView(num, new LinearLayout.LayoutParams(dp(c, 24), dp(c, 24)));
        TextView t = text(c, label, 13.5f, textColor, false);
        t.setPadding(dp(c, 12), 0, 0, 0);
        r.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        return r;
    }

    private static TextView button(Context c, String label, int fg, int bg, boolean primary) {
        TextView b = text(c, label, 15, fg, true);
        b.setGravity(Gravity.CENTER);
        GradientDrawable shape = rounded(c, bg, 100, 0, 0);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(withAlpha(fg, 0x33)), shape, null));
        b.setClickable(true);
        b.setFocusable(true);
        return b;
    }

    private static void openManager(Activity a) {
        for (String pkg : MANAGER_PACKAGES) {
            try {
                Intent i = a.getPackageManager().getLaunchIntentForPackage(pkg);
                if (i != null) {
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    a.startActivity(i);
                    return;
                }
            } catch (Throwable ignored) {
            }
        }
        Toast.makeText(a, R.string.lsposed_missing_not_installed, Toast.LENGTH_LONG).show();
    }

    private static TextView text(Context c, String s, float size, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private static GradientDrawable rounded(Context c, int color, int radiusDp, int strokeDp, int strokeColor) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(c, radiusDp));
        if (strokeDp > 0) d.setStroke(dp(c, strokeDp), strokeColor);
        return d;
    }

    private static int withAlpha(int color, int alpha) {
        return (alpha << 24) | (color & 0x00FFFFFF);
    }

    private static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }
}
