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

    // ---- User-picked theme color. 0 = follow the wallpaper (system dynamic color).
    private static final String SEED_PREFS = "app_settings";
    private static final String SEED_KEY = "theme_seed";
    private static volatile int cachedSeed = Integer.MIN_VALUE;

    /** Seed colour chosen in Settings, or 0 when the app follows the system palette. */
    public static int seed(Context ctx) {
        if (cachedSeed == Integer.MIN_VALUE) {
            cachedSeed = ctx.getApplicationContext()
                    .getSharedPreferences(SEED_PREFS, Context.MODE_PRIVATE).getInt(SEED_KEY, 0);
        }
        return cachedSeed;
    }

    public static void setSeed(Context ctx, int seedColor) {
        cachedSeed = seedColor;
        ctx.getApplicationContext().getSharedPreferences(SEED_PREFS, Context.MODE_PRIVATE)
                .edit().putInt(SEED_KEY, seedColor).apply();
    }

    /**
     * Builds a tonal palette entry from the seed hue the way Material 3 does: fixed chroma per
     * family, and tone = CIE L* (0 = white ... 1000 = black on the system's 0-1000 scale).
     */
    private static int seededTone(int seed, String family, int tone) {
        float[] lch = argbToLch(seed);
        float hue = lch[2];
        float chroma;
        switch (family) {
            case "accent1":
                chroma = 48f;
                break;
            case "accent2":
                chroma = 16f;
                break;
            case "accent3":
                chroma = 24f;
                hue = (hue + 60f) % 360f;
                break;
            case "neutral2":
                chroma = 8f;
                break;
            default:
                chroma = 4f;
                break;
        }
        float l = Math.max(0f, Math.min(100f, 100f - tone / 10f));
        return lchToArgb(l, chroma, hue);
    }

    private static float[] argbToLch(int argb) {
        double r = srgbToLinear(((argb >> 16) & 0xFF) / 255.0);
        double g = srgbToLinear(((argb >> 8) & 0xFF) / 255.0);
        double b = srgbToLinear((argb & 0xFF) / 255.0);
        double x = (0.4124564 * r + 0.3575761 * g + 0.1804375 * b) / 0.95047;
        double y = (0.2126729 * r + 0.7151522 * g + 0.0721750 * b);
        double z = (0.0193339 * r + 0.1191920 * g + 0.9503041 * b) / 1.08883;
        double fx = labF(x);
        double fy = labF(y);
        double fz = labF(z);
        double l = 116 * fy - 16;
        double a = 500 * (fx - fy);
        double bb = 200 * (fy - fz);
        double c = Math.sqrt(a * a + bb * bb);
        double h = Math.toDegrees(Math.atan2(bb, a));
        if (h < 0) {
            h += 360;
        }
        return new float[]{(float) l, (float) c, (float) h};
    }

    /** LCh -> sRGB, lowering chroma until the colour fits inside the sRGB gamut. */
    private static int lchToArgb(float l, float c, float h) {
        if (l <= 0.0f) {
            return 0xFF000000;
        }
        if (l >= 100f) {
            return 0xFFFFFFFF;
        }
        float lo = 0f;
        float hi = c;
        int best = lchToRgbOrNeg(l, 0f, h);
        for (int i = 0; i < 14; i++) {
            float mid = (lo + hi) / 2f;
            int rgb = lchToRgbOrNeg(l, mid, h);
            if (rgb != -1) {
                best = rgb;
                lo = mid;
            } else {
                hi = mid;
            }
        }
        int exact = lchToRgbOrNeg(l, c, h);
        return 0xFF000000 | (exact != -1 ? exact : best);
    }

    /** Returns 0xRRGGBB, or -1 when the colour is outside the sRGB gamut. */
    private static int lchToRgbOrNeg(float l, float c, float h) {
        double a = c * Math.cos(Math.toRadians(h));
        double b = c * Math.sin(Math.toRadians(h));
        double fy = (l + 16) / 116.0;
        double fx = fy + a / 500.0;
        double fz = fy - b / 200.0;
        double x = labFInv(fx) * 0.95047;
        double y = labFInv(fy);
        double z = labFInv(fz) * 1.08883;
        double r = 3.2404542 * x - 1.5371385 * y - 0.4985314 * z;
        double g = -0.9692660 * x + 1.8760108 * y + 0.0415560 * z;
        double bl = 0.0556434 * x - 0.2040259 * y + 1.0572252 * z;
        double eps = 0.0005;
        if (r < -eps || r > 1 + eps || g < -eps || g > 1 + eps || bl < -eps || bl > 1 + eps) {
            return -1;
        }
        int ri = to8(linearToSrgb(r));
        int gi = to8(linearToSrgb(g));
        int bi = to8(linearToSrgb(bl));
        return (ri << 16) | (gi << 8) | bi;
    }

    private static int to8(double v) {
        return (int) Math.round(Math.max(0.0, Math.min(1.0, v)) * 255.0);
    }

    private static double srgbToLinear(double v) {
        return v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }

    private static double linearToSrgb(double v) {
        v = Math.max(0.0, Math.min(1.0, v));
        return v <= 0.0031308 ? v * 12.92 : 1.055 * Math.pow(v, 1 / 2.4) - 0.055;
    }

    private static double labF(double t) {
        return t > 216.0 / 24389.0 ? Math.cbrt(t) : (24389.0 / 27.0 * t + 16) / 116.0;
    }

    private static double labFInv(double t) {
        double t3 = t * t * t;
        return t3 > 216.0 / 24389.0 ? t3 : (116 * t - 16) / (24389.0 / 27.0);
    }

    /** The device's own wallpaper accent (ignores the user's seed), for the "Dynamic" swatch. */
    public static int dynamicAccent(Context ctx) {
        try {
            Resources res = ctx.getResources();
            int id = res.getIdentifier(isDark(ctx) ? "system_accent1_200" : "system_accent1_600",
                    "color", "android");
            if (id != 0) {
                return res.getColor(id, ctx.getTheme());
            }
        } catch (Throwable ignored) {
            // fall through to the seed
        }
        return isDark(ctx) ? SEED_A1_200 : SEED_A1_700;
    }

    /** The primary tone shown on a swatch for a given seed (what the app's accent will be). */
    public static int previewAccent(int seed, boolean dark) {
        return seededTone(seed, "accent1", dark ? 200 : 600);
    }

    /** Resolves {@code android:color/system_<family>_<tone>}, e.g. family="accent1", tone=600. */
    private static int token(Context ctx, String family, int tone, int fallback) {
        int seed = seed(ctx);
        if (seed != 0) {
            return seededTone(seed, family, tone);
        }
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
    private static final int SEED_N1_700 = 0xFF605D62;
    private static final int SEED_N1_800 = 0xFF313033;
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

    /**
     * Page background. Not pure black / white any more: dark mode uses a deep tinted grey and
     * light mode a soft grey, so cards, buttons and switches always separate from the page.
     */
    public static int background(Context ctx) {
        return isDark(ctx)
                ? token(ctx, "neutral1", 900, SEED_N1_900)
                : mix(token(ctx, "neutral1", 100, SEED_N1_100),
                        token(ctx, "neutral1", 50, SEED_N1_50), 0.45f);
    }

    /** Card surface: clearly lighter than the page in dark mode, white-ish on the grey page in light mode. */
    public static int surfaceContainer(Context ctx) {
        return isDark(ctx)
                ? token(ctx, "neutral1", 800, SEED_N1_800)
                : token(ctx, "neutral1", 10, SEED_N1_10);
    }

    /** Controls that sit on a card (tiles, tracks, chips): a visible step away from the card. */
    public static int surfaceContainerHigh(Context ctx) {
        return isDark(ctx)
                ? mix(token(ctx, "neutral1", 800, SEED_N1_800),
                        token(ctx, "neutral1", 600, SEED_N1_700), 0.5f)
                : token(ctx, "neutral1", 100, SEED_N1_100);
    }

    private static int mix(int a, int b, float t) {
        int r = Math.round(((a >> 16) & 0xFF) * (1 - t) + ((b >> 16) & 0xFF) * t);
        int g = Math.round(((a >> 8) & 0xFF) * (1 - t) + ((b >> 8) & 0xFF) * t);
        int bl = Math.round((a & 0xFF) * (1 - t) + (b & 0xFF) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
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
