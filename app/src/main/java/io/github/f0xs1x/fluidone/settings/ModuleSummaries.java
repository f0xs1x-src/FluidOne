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

import android.content.Context;
import android.content.SharedPreferences;
import io.github.f0xs1x.fluidone.R;

/** Short human readable state strings shown on the Home cards and Settings rows. */
final class ModuleSummaries {
    private ModuleSummaries() {}

    static String genie(Context ctx, SharedPreferences prefs) {
        if (prefs.getBoolean(ModulePrefs.KEY_BA31K_ENABLED, ModulePrefs.DEF_BA31K_ENABLED)) {
            return "ba31k";
        }
        return prefs.getBoolean(ModulePrefs.KEY_GENIE_ENABLED, ModulePrefs.DEF_GENIE_ENABLED)
                ? prefs.getInt(ModulePrefs.KEY_GENIE_STRENGTH, ModulePrefs.DEF_GENIE_STRENGTH) + "%"
                : ctx.getString(R.string.summary_off);
    }

    static String homeWallpaper(Context ctx, SharedPreferences prefs) {
        if (!prefs.getBoolean(
                ModulePrefs.KEY_HOME_WP_SYNC_ENABLED, ModulePrefs.DEF_HOME_WP_SYNC_ENABLED)) {
            return ctx.getString(R.string.summary_off);
        }
        boolean iconsOn = prefs.getBoolean(
                ModulePrefs.KEY_HOME_ICON_ANIM_ENABLED, ModulePrefs.DEF_HOME_ICON_ANIM_ENABLED);
        boolean wpOn = prefs.getBoolean(
                ModulePrefs.KEY_WALLPAPER_ANIM_ENABLED, ModulePrefs.DEF_WALLPAPER_ANIM_ENABLED);
        int icons = prefs.getInt(ModulePrefs.KEY_HOME_ICON_SCALE, ModulePrefs.DEF_HOME_ICON_SCALE);
        int wp = prefs.getInt(
                ModulePrefs.KEY_WALLPAPER_ZOOM_SCALE, ModulePrefs.DEF_WALLPAPER_ZOOM_SCALE);
        if (!iconsOn && !wpOn) {
            return ctx.getString(R.string.summary_off);
        }
        if (iconsOn && wpOn) {
            return icons + "% / " + wp + "%";
        }
        return iconsOn
                ? ctx.getString(R.string.hw_icons_pct, icons)
                : ctx.getString(R.string.summary_wp_pct, wp);
    }

    static String noTarget(Context ctx, SharedPreferences prefs) {
        return prefs.getBoolean(ModulePrefs.KEY_NO_TARGET_ENABLED, ModulePrefs.DEF_NO_TARGET_ENABLED)
                ? prefs.getInt(ModulePrefs.KEY_NO_TARGET_END_SCALE, ModulePrefs.DEF_NO_TARGET_END_SCALE)
                        + "%"
                : ctx.getString(R.string.summary_off);
    }
}
