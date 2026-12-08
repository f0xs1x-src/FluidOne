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

import android.app.Application;
import com.google.android.material.color.DynamicColors;
import androidx.appcompat.app.AppCompatDelegate;

/**
 * Settings-app only Application class. This never runs inside a hooked host process (One UI
 * Home / System UI) - it only exists so the module's own settings UI can opt every stock
 * Material component (dialogs, buttons, etc.) into Material You dynamic color, matching the
 * hand-tinted screens built on {@link MaterialYouPalette}.
 */
public final class FluidOneApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        String mode = getSharedPreferences("app_settings", MODE_PRIVATE).getString("theme", "auto");
        AppCompatDelegate.setDefaultNightMode("light".equals(mode) ? AppCompatDelegate.MODE_NIGHT_NO
                : "dark".equals(mode) ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        DynamicColors.applyToActivitiesIfAvailable(this);
    }
}
