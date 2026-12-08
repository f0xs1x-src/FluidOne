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
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.SweepGradient;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import io.github.f0xs1x.fluidone.R;
import java.util.ArrayList;
import java.util.List;

/**
 * App "Settings" page of the main pager: large centered title, a Light/Auto/Dark theme
 * picker with live phone previews, language, help and about, all in grouped cards.
 */
final class AppSettingsPage {
    private static final String PREFS = "app_settings";
    private static final String KEY_THEME = "theme";
    private static final String[] THEME_TAGS = {"light", "auto", "dark"};
    private static final int[] THEME_NAME_RES = {R.string.ui_theme_light, R.string.ui_theme_auto,
            R.string.ui_theme_dark};
    private static final int[] SEED_COLORS = {
            0, 0xFF3F6FD8, 0xFF00897B, 0xFF43A047, 0xFFF57C00, 0xFFE53935, 0xFFD81B60, 0xFF8E4EC6};
    private static final int[] THEME_MODES = {
            ThemePreviewView.LIGHT, ThemePreviewView.AUTO, ThemePreviewView.DARK};

    private final Activity activity;
    private final SharedPreferences appPrefs;
    private final ScrollView scroll;
    private final CollapsingBar bar;
    private final LinearLayout content;
    private final List<Runnable> refreshers = new ArrayList<>();

    private final int cardColor;
    private final int textColor;
    private final int subColor;
    private final int accent;

    AppSettingsPage(Activity activity) {
        this.activity = activity;
        this.appPrefs = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        this.cardColor = MaterialYouPalette.surfaceContainer(activity);
        this.textColor = MaterialYouPalette.onSurface(activity);
        this.subColor = MaterialYouPalette.onSurfaceVariant(activity);
        this.accent = MaterialYouPalette.primary(activity);

        content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), 0, dp(18), dp(8));

        scroll = new ScrollView(activity);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.addView(content);

        View header = SettingsUiHelper.addPageHeader(
                content, activity.getString(R.string.ui_settings_title),
                activity.getString(R.string.ui_settings_sub));
        bar = CollapsingBar.attach(activity, scroll, header,
                activity.getString(R.string.ui_settings_title), null, false);

        buildThemeCard();
        buildColorCard();
        buildGeneralCard();
        buildAboutCard();
        refresh();
    }

    View getView() {
        return bar.getView();
    }

    void setInsets(int top, int bottom) {
        scroll.setPadding(0, top, 0, bottom);
        bar.setTopInset(top);
    }

    void refresh() {
        for (Runnable r : refreshers) {
            r.run();
        }
    }

    // ------------------------------------------------------------------ cards

    private void buildThemeCard() {
        LinearLayout card = card();
        card.setPadding(dp(10), dp(16), dp(10), dp(14));

        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setBaselineAligned(false);
        card.addView(row, new LinearLayout.LayoutParams(-1, -2));

        final TextView[] names = new TextView[3];
        final RadioMark[] radios = new RadioMark[3];
        final ThemePreviewView[] previews = new ThemePreviewView[3];
        for (int i = 0; i < 3; i++) {
            final int index = i;
            LinearLayout item = new LinearLayout(activity);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER_HORIZONTAL);
            item.setPadding(dp(2), dp(4), dp(2), dp(2));
            item.setBackground(SettingsUiHelper.roundedRipple(
                    activity, Color.TRANSPARENT, dp(18)));
            item.setOnClickListener(v -> selectTheme(index));

            ThemePreviewView preview = new ThemePreviewView(activity);
            preview.setMode(THEME_MODES[i]);
            preview.setAccent(accent);
            preview.setOutline(MaterialYouPalette.outline(activity));
            item.addView(preview, new LinearLayout.LayoutParams(dp(76), dp(56)));

            names[i] = label(activity.getString(THEME_NAME_RES[i]), 12.5f, subColor, true);
            names[i].setPadding(0, dp(8), 0, dp(4));
            names[i].setGravity(Gravity.CENTER);
            item.addView(names[i], new LinearLayout.LayoutParams(-2, -2));

            radios[i] = new RadioMark(activity, subColor, accent);
            item.addView(radios[i], new LinearLayout.LayoutParams(dp(26), dp(26)));

            row.addView(item, new LinearLayout.LayoutParams(0, -2, 1f));
            previews[i] = preview;
        }
        refreshers.add(() -> {
            String current = appPrefs.getString(KEY_THEME, "auto");
            for (int i = 0; i < 3; i++) {
                boolean selected = THEME_TAGS[i].equals(current);
                previews[i].setSelected(selected);
                names[i].setTextColor(selected ? accent : subColor);
                radios[i].setChecked(selected);
            }
        });
    }

    private void buildColorCard() {
        LinearLayout card = card();
        card.setPadding(dp(20), dp(16), dp(20), dp(10));

        card.addView(label(activity.getString(R.string.ui_color_title), 17, textColor, true));
        TextView sub = label(activity.getString(R.string.ui_color_sub), 13, subColor, false);
        sub.setPadding(0, dp(2), 0, dp(10));
        card.addView(sub);

        final boolean dark = MaterialYouPalette.isDark(activity);
        final SwatchView[] swatches = new SwatchView[SEED_COLORS.length];
        for (int r = 0; r < 2; r++) {
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            card.addView(row, new LinearLayout.LayoutParams(-1, -2));
            for (int c = 0; c < 4; c++) {
                final int i = r * 4 + c;
                int seed = SEED_COLORS[i];
                SwatchView sw = new SwatchView(activity,
                        seed == 0 ? MaterialYouPalette.dynamicAccent(activity)
                                : MaterialYouPalette.previewAccent(seed, dark),
                        seed == 0, textColor);
                sw.setOnClickListener(v -> selectSeed(i, swatches));
                swatches[i] = sw;
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(64), 1f);
                row.addView(sw, lp);
            }
        }
        int current = MaterialYouPalette.seed(activity);
        for (int i = 0; i < SEED_COLORS.length; i++) {
            swatches[i].setSelected(SEED_COLORS[i] == current, false);
        }
    }

    private void selectSeed(int index, SwatchView[] swatches) {
        int seed = SEED_COLORS[index];
        if (seed == MaterialYouPalette.seed(activity)) {
            return;
        }
        for (int i = 0; i < swatches.length; i++) {
            swatches[i].setSelected(i == index, true);
        }
        MaterialYouPalette.setSeed(activity, seed);
        // Re-create after the check animation so every screen re-reads the new palette.
        swatches[index].postDelayed(activity::recreate, 260);
    }

    private void buildGeneralCard() {
        LinearLayout card = card();
        addRow(card, activity.getString(R.string.ui_language),
                activity.getString(R.string.ui_language_sub), this::showLanguageDialog, true, true);
    }

    private void buildAboutCard() {
        LinearLayout card = card();
        addRow(card, activity.getString(R.string.ui_help), null, () -> SettingsUiHelper.tintDialog(new MaterialAlertDialogBuilder(activity)
                .setTitle(activity.getString(R.string.ui_help))
                .setMessage(activity.getString(R.string.ui_help_msg))
                .setPositiveButton(android.R.string.ok, null)
                .show()), true, false);
        addRow(card, activity.getString(R.string.ui_about), null, () -> SettingsUiHelper.tintDialog(new MaterialAlertDialogBuilder(activity)
                .setTitle(activity.getString(R.string.ui_about_title))
                .setMessage(activity.getString(R.string.ui_about_msg))
                .setPositiveButton(android.R.string.ok, null)
                .show()), false, true);
    }

    // ------------------------------------------------------------------ actions

    private void selectTheme(int index) {
        String tag = THEME_TAGS[index];
        appPrefs.edit().putString(KEY_THEME, tag).apply();
        refresh();
        AppCompatDelegate.setDefaultNightMode("light".equals(tag)
                ? AppCompatDelegate.MODE_NIGHT_NO
                : "dark".equals(tag) ? AppCompatDelegate.MODE_NIGHT_YES
                        : AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }

    private static final String[] LANG_TAGS = {"", "en", "id", "zh-CN", "ru"};

    private int currentLanguageIndex() {
        LocaleListCompat locales = AppCompatDelegate.getApplicationLocales();
        if (locales.isEmpty() || locales.get(0) == null) {
            return 0;
        }
        String lang = locales.get(0).getLanguage();
        if ("in".equals(lang)) {
            lang = "id";
        }
        for (int i = 1; i < LANG_TAGS.length; i++) {
            if (LANG_TAGS[i].startsWith(lang)) {
                return i;
            }
        }
        return 0;
    }

    private void showLanguageDialog() {
        String[] labels = {
                activity.getString(R.string.ui_lang_auto),
                "English",
                "Bahasa Indonesia",
                "中文 (简体)",
                "Русский"};
        OptionSheet.show(activity, activity.getString(R.string.ui_language), labels,
                currentLanguageIndex(), which -> {
                    String tag = LANG_TAGS[which];
                    AppCompatDelegate.setApplicationLocales(tag.isEmpty()
                            ? LocaleListCompat.getEmptyLocaleList()
                            : LocaleListCompat.forLanguageTags(tag));
                });
    }

    // ------------------------------------------------------------------ rows

    private LinearLayout card() {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(cardColor);
        bg.setCornerRadius(dp(20));
        card.setBackground(bg);
        card.setPadding(dp(20), 0, dp(20), 0);
        card.setClipToPadding(false);
        SettingsUiHelper.clipRounded(card, dp(20));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(14);
        content.addView(card, lp);
        return card;
    }

    private void addRow(LinearLayout card, String title, String subtitle, Runnable onClick,
            boolean first, boolean last) {
        if (card.getChildCount() > 0) {
            View line = new View(activity);
            line.setBackgroundColor(SettingsUiHelper.dividerColor(activity));
            card.addView(line, new LinearLayout.LayoutParams(-1, Math.max(1, dp(1) / 2)));
        }
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(dp(20), dp(subtitle == null ? 18 : 14), dp(20), dp(subtitle == null ? 18 : 14));
        row.setBackground(SettingsUiHelper.cardRipple(
                activity, first ? dp(20) : 0, last ? dp(20) : 0));
        row.addView(label(title, 17, textColor, true));
        if (subtitle != null) {
            TextView sub = label(subtitle, 13, subColor, false);
            sub.setPadding(0, dp(2), 0, 0);
            row.addView(sub);
        }
        row.setOnClickListener(v -> onClick.run());
        card.addView(row, SettingsUiHelper.bleedParams(activity));
    }

    private TextView label(String text, float sp, int color, boolean bold) {
        TextView tv = new TextView(activity);
        tv.setText(text);
        tv.setTextSize(sp);
        tv.setTextColor(color);
        if (bold) {
            tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        }
        return tv;
    }

    private int dp(float v) {
        return Math.round(activity.getResources().getDisplayMetrics().density * v);
    }

    // ------------------------------------------------------------------ custom views

    /** Radio indicator: grey ring, or accent ring with a filled dot when checked. */
    /** Round colour swatch with an animated selection ring and check mark. */
    private static final class SwatchView extends View {
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint tick = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int color;
        private final boolean dynamic;
        private final int ringColor;
        private float level;
        private android.animation.ValueAnimator anim;

        SwatchView(Context ctx, int color, boolean dynamic, int ringColor) {
            super(ctx);
            this.color = color;
            this.dynamic = dynamic;
            this.ringColor = ringColor;
            float d = ctx.getResources().getDisplayMetrics().density;
            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(3f * d);
            tick.setStyle(Paint.Style.STROKE);
            tick.setStrokeWidth(2.6f * d);
            tick.setStrokeCap(Paint.Cap.ROUND);
            tick.setStrokeJoin(Paint.Join.ROUND);
            tick.setColor(Color.WHITE);
            setClickable(true);
        }

        void setSelected(boolean selected, boolean animate) {
            float target = selected ? 1f : 0f;
            if (anim != null) {
                anim.cancel();
            }
            if (!animate) {
                level = target;
                invalidate();
                return;
            }
            anim = android.animation.ValueAnimator.ofFloat(level, target);
            anim.setDuration(240);
            anim.setInterpolator(new android.view.animation.OvershootInterpolator(1.6f));
            anim.addUpdateListener(a -> {
                level = (float) a.getAnimatedValue();
                invalidate();
            });
            anim.start();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float d = getResources().getDisplayMetrics().density;
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float full = 22f * d;                 // swatch radius
            float r = full - (4f * d) * level;    // shrinks a little when selected
            if (dynamic) {
                fill.setShader(new SweepGradient(cx, cy, new int[]{
                        color, MaterialYouPalette.tertiary(getContext()),
                        MaterialYouPalette.primaryContainer(getContext()), color}, null));
            } else {
                fill.setShader(null);
                fill.setColor(color);
            }
            canvas.drawCircle(cx, cy, r, fill);
            if (level > 0.01f) {
                ring.setColor(ringColor);
                ring.setAlpha(Math.round(255f * Math.min(1f, level)));
                canvas.drawCircle(cx, cy, full - ring.getStrokeWidth() / 2f, ring);
                float s = d * Math.max(0f, Math.min(1f, level));
                tick.setAlpha(Math.round(255f * Math.min(1f, level)));
                canvas.drawLine(cx - 6f * s, cy + 0.5f * s, cx - 1.8f * s, cy + 4.8f * s, tick);
                canvas.drawLine(cx - 1.8f * s, cy + 4.8f * s, cx + 6.5f * s, cy - 4.6f * s, tick);
            }
        }
    }

    private static final class RadioMark extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int idleColor;
        private final int checkedColor;
        private boolean checked;

        RadioMark(Context context, int idleColor, int checkedColor) {
            super(context);
            this.idleColor = idleColor;
            this.checkedColor = checkedColor;
        }

        void setChecked(boolean checked) {
            this.checked = checked;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float d = getResources().getDisplayMetrics().density;
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float stroke = 2f * d;
            float r = Math.min(getWidth(), getHeight()) / 2f - stroke;
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(stroke);
            paint.setColor(checked ? checkedColor : idleColor);
            canvas.drawCircle(cx, cy, r, paint);
            if (checked) {
                paint.setStyle(Paint.Style.FILL);
                canvas.drawCircle(cx, cy, r * 0.58f, paint);
            }
        }
    }
}
