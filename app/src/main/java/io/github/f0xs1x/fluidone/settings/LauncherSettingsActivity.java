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

import android.graphics.Insets;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import androidx.appcompat.app.AppCompatActivity;
import io.github.f0xs1x.fluidone.R;

/** Launcher Settings screen: compact top bar plus {@link LauncherSettingsPage}. */
public final class LauncherSettingsActivity extends AppCompatActivity {
    private LauncherSettingsPage page;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        int bg = MaterialYouPalette.background(this);
        getWindow().setBackgroundDrawable(new ColorDrawable(bg));

        final LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(8), dp(18), dp(28));
        final View header = SettingsUiHelper.addSubpageHeader(root,
                getString(R.string.ui_ls_title), getString(R.string.ui_ls_sub),
                v -> finish());

        ScrollView scroll = new ScrollView(this);
        page = new LauncherSettingsPage(this, scroll);
        root.addView(page.getView(), new LinearLayout.LayoutParams(-1, -2));

        scroll.setBackgroundColor(bg);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.addView(root);
        scroll.setOnApplyWindowInsetsListener((v, insets) -> {
            Insets bars = insets.getInsets(WindowInsets.Type.systemBars());
            root.setPadding(dp(18) + bars.left, dp(8) + bars.top,
                    dp(18) + bars.right, dp(28) + bars.bottom);
            return WindowInsets.CONSUMED;
        });
        CollapsingBar bar = CollapsingBar.attach(this, scroll, header, getString(R.string.ui_ls_title),
                v -> finish(), true);
        setContentView(bar.getView());
        SettingsUiHelper.applySystemBars(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (page != null) {
            page.refresh();
        }
    }

    @Override
    protected void onDestroy() {
        if (page != null) {
            page.destroy();
        }
        super.onDestroy();
    }

    private int dp(float v) {
        return Math.round(getResources().getDisplayMetrics().density * v);
    }
}
