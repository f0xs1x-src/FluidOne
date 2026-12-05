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
import android.os.SystemClock;

/**
 * Single source of truth for "is the module really loaded by LSPosed?".
 *
 * <p>The old check used {@code Class.forName("de.robv.android.xposed.XposedBridge")} from the
 * app class loader. LSPosed deliberately hides the bridge from regular app class loaders, so
 * that check reported "not active" even when everything was set up correctly. Two signals that
 * actually work are used instead:</p>
 * <ol>
 *   <li><b>Self hook</b> - when FluidOne itself is in its own scope, {@code Entry} replaces
 *       {@link #isHooked()} with a constant {@code true}.</li>
 *   <li><b>Heartbeat</b> - every hooked process (One UI Home / System UI) calls
 *       {@link SettingsProvider} as soon as it loads. The provider stamps that moment here.
 *       A stamp made after the current boot proves LSPosed is injecting the module, even if
 *       the FluidOne app was not ticked in the scope list.</li>
 * </ol>
 */
public final class ModuleStatus {
    private static final String PREFS = "module_status";
    private static final String KEY_LAST_PING = "last_ping_wall_ms";

    private ModuleStatus() {}

    /**
     * Always {@code false} when read normally. LSPosed replaces the body with {@code true}
     * inside {@code Entry} when this app process is hooked. Kept as a non-trivial body so the
     * compiler can't constant-fold the call site away.
     */
    public static boolean isHooked() {
        return System.nanoTime() == Long.MIN_VALUE;
    }

    /** Called by {@link SettingsProvider} whenever a hooked process reaches the app. */
    static void recordPing(Context context) {
        try {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putLong(KEY_LAST_PING, System.currentTimeMillis()).apply();
        } catch (Throwable ignored) {
        }
    }

    /** True if a hooked process contacted the provider since the device last booted. */
    static boolean hasPingSinceBoot(Context context) {
        try {
            SharedPreferences p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            long last = p.getLong(KEY_LAST_PING, 0L);
            long bootWall = System.currentTimeMillis() - SystemClock.elapsedRealtime();
            return last > bootWall;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean isActive(Context context) {
        return isHooked() || hasPingSinceBoot(context);
    }
}
