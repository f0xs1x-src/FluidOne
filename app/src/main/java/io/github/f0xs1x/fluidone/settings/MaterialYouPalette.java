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
import android.content.res.Configuration;
import android.content.res.Resources;

/**
 * Material You (Material 3 dynamic color) tonal roles, read straight from the framework's
 * wallpaper-derived {@code system_accent1/2/3} and {@code system_neutral1/2} tonal palettes
 * (public since Android 12 / API 31) and mapped onto the standard M3 light/dark role table.
 *
 * <p>Every settings screen in the app pulls its colors from here, so the whole UI re-tints
 * itself to match the device wallpaper, the same way LSPosed Manager / KernelSU's Material
 * You builds do. If a ROM strips those tokens (rare, pre-monet forks), each lookup quietly
 * falls back to a fixed MIUI-style deep-violet seed so the UI never breaks.</p>
 */
public final class MaterialYouPalette {

    private MaterialYouPalette() {}

    public static boolean isDark(Context ctx) {
        int night = ctx.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return night == Configuration.UI_MODE_NIGHT_YES;
    }

    /** Resolves {@code android:color/system_<family>_<tone>}, e.g. family="accent1", tone=600. */
    private static int token(Context ctx, String family, int tone, int fallback) {
        try {
            Resources res = ctx.getResources();
            int resId = res.getIdentifier("system_" + family + "_" + tone, "color", "android");
            if (resId != 0) {
                return res.getColor(resId, ctx.getTheme());
            }
        } catch (Throwable ignored) {
            // OEM/AOSP fork without dynamic color tokens - use the seed fallback below.
        }
        return fallback;
    }

    // ---- Brand seed (MIUI-style deep violet), used only if the device has no dynamic tokens.
    private static final int SEED_A1_0 = 0xFFFFFFFF;
    private static final int SEED_A1_100 = 0xFFEADDFF;
    private static final int SEED_A1_200 = 0xFFD0BCFF;
    private static final int SEED_A1_700 = 0xFF6750A4;
    private static final int SEED_A1_800 = 0xFF4F378B;
    private static final int SEED_A1_900 = 0xFF21005D;
    private static final int SEED_N1_10 = 0xFFFFFBFE;
    private static final int SEED_N1_50 = 0xFFF3EDF7;
    private static final int SEED_N1_100 = 0xFFE7E0EC;
    private static final int SEED_N1_700 = 0xFF313033;
    private static final int SEED_N1_800 = 0xFF201F23;
    private static final int SEED_N1_900 = 0xFF1C1B1F;
    private static final int SEED_N2_200 = 0xFFCAC4D0;
    private static final int SEED_N2_400 = 0xFF938F99;
    private static final int SEED_N2_500 = 0xFF79747E;
    private static final int SEED_N2_700 = 0xFF49454F;

    /** M3 "primary" role: tone40 light / tone80 dark. */
    public static int primary(Context ctx) {
        return isDark(ctx)
                ? token(ctx, "accent1", 200, SEED_A1_200)
                : token(ctx, "accent1", 600, SEED_A1_700);
    }

    /** M3 "onPrimary" role: tone100 light / tone20 dark. */
    public static int onPrimary(Context ctx) {
        return isDark(ctx)
                ? token(ctx, "accent1", 800, SEED_A1_800)
                : token(ctx, "accent1", 0, SEED_A1_0);
    }

    /** M3 "primaryContainer" role: tone90 light / tone30 dark. */
    public static int primaryContainer(Context ctx) {
        return isDark(ctx)
                ? token(ctx, "accent1", 700, SEED_A1_700)
                : token(ctx, "accent1", 100, SEED_A1_100);
    }

    /** M3 "onPrimaryContainer" role: tone10 light / tone90 dark. */
    public static int onPrimaryContainer(Context ctx) {
        return isDark(ctx)
                ? token(ctx, "accent1", 100, SEED_A1_100)
                : token(ctx, "accent1", 900, SEED_A1_900);
    }

    /** A second hue (system_accent3) used for gradients / secondary accents, MIUI two-tone style. */
    public static int tertiary(Context ctx) {
        return isDark(ctx)
                ? token(ctx, "accent3", 300, 0xFFEFB8C8)
                : token(ctx, "accent3", 600, 0xFF7D5260);
    }

    public static int background(Context ctx) {
        return isDark(ctx)
                ? token(ctx, "neutral1", 900, SEED_N1_900)
                : token(ctx, "neutral1", 10, SEED_N1_10);
    }

    /** Flat MIUI/One-UI style card surface - one step above background. */
    public static int surfaceContainer(Context ctx) {
        return isDark(ctx)
                ? token(ctx, "neutral1", 800, SEED_N1_800)
                : token(ctx, "neutral1", 50, SEED_N1_50);
    }

    public static int surfaceContainerHigh(Context ctx) {
        return isDark(ctx)
                ? token(ctx, "neutral1", 700, SEED_N1_700)
                : token(ctx, "neutral1", 100, SEED_N1_100);
    }

    public static int onSurface(Context ctx) {
        return isDark(ctx)
                ? token(ctx, "neutral1", 50, SEED_N1_50)
                : token(ctx, "neutral1", 900, SEED_N1_900);
    }

    public static int onSurfaceVariant(Context ctx) {
        return isDark(ctx)
                ? token(ctx, "neutral2", 200, SEED_N2_200)
                : token(ctx, "neutral2", 700, SEED_N2_700);
    }

    public static int outline(Context ctx) {
        return isDark(ctx)
                ? token(ctx, "neutral2", 400, SEED_N2_400)
                : token(ctx, "neutral2", 500, SEED_N2_500);
    }

    /** M3's error role is intentionally fixed, not wallpaper-derived. */
    public static int error(Context ctx) {
        return isDark(ctx) ? 0xFFFFB4AB : 0xFFBA1A1A;
    }

    /** Fixed success green (status dot "active"), kept legible against both schemes. */
    public static int success(Context ctx) {
        return isDark(ctx) ? 0xFF8BD68B : 0xFF2E7D32;
    }

    /** Fixed warning amber (status dot "inactive / waiting for LSPosed"). */
    public static int warning(Context ctx) {
        return isDark(ctx) ? 0xFFFFCC80 : 0xFFB95C00;
    }
}
