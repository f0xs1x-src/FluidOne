package io.github.f0xs1x.fluidone.settings;

import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.app.AlertDialog;
import androidx.core.os.LocaleListCompat;

/** App-level preferences, separate from launcher animation controls. */
public final class AppSettingsActivity extends AppCompatActivity {
    private int dp(float n) { return (int) (n * getResources().getDisplayMetrics().density + .5f); }
    private TextView text(String value, int size, int color, boolean bold) {
        TextView v = new TextView(this); v.setText(value); v.setTextSize(size); v.setTextColor(color);
        if (bold) v.setTypeface(Typeface.DEFAULT, Typeface.BOLD); return v;
    }
    private GradientDrawable bg(int color) { GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(26)); return d; }
    @Override protected void onCreate(Bundle state) {
        String savedTheme = getSharedPreferences("app_settings", MODE_PRIVATE).getString("theme", "auto");
        AppCompatDelegate.setDefaultNightMode("light".equals(savedTheme) ? AppCompatDelegate.MODE_NIGHT_NO
                : "dark".equals(savedTheme) ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        super.onCreate(state);
        int background = MaterialYouPalette.background(this), surface = MaterialYouPalette.surfaceContainer(this);
        int primary = MaterialYouPalette.primary(this), foreground = MaterialYouPalette.onSurface(this), secondary = MaterialYouPalette.onSurfaceVariant(this);
        getWindow().setStatusBarColor(background); getWindow().setNavigationBarColor(background);
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(26), dp(20), dp(28)); root.setBackgroundColor(background);
        LinearLayout heading = new LinearLayout(this); heading.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = text("‹", 34, foreground, false); back.setGravity(Gravity.CENTER);
        heading.addView(back, new LinearLayout.LayoutParams(dp(42), dp(54)));
        back.setOnClickListener(v -> finish());
        TextView title = text("Settings", 32, foreground, true); title.setPadding(dp(8), dp(14), 0, dp(26));
        heading.addView(title); root.addView(heading);

        LinearLayout appearance = card(root, surface);
        TextView appearanceTitle = text("Appearance", 18, foreground, true); appearanceTitle.setPadding(0, 0, 0, dp(14)); appearance.addView(appearanceTitle);
        String[] modes = {"Light", "Auto", "Dark"};
        String[] tags = {"light", "auto", "dark"};
        LinearLayout choices = new LinearLayout(this); choices.setGravity(Gravity.CENTER); appearance.addView(choices);
        SharedPreferences prefs = getSharedPreferences("app_settings", MODE_PRIVATE);
        String current = prefs.getString("theme", "auto");
        for (int i = 0; i < modes.length; i++) {
            final String mode = tags[i];
            LinearLayout item = new LinearLayout(this); item.setOrientation(LinearLayout.VERTICAL); item.setGravity(Gravity.CENTER);
            TextView preview = text(i == 0 ? "☀" : i == 1 ? "◐" : "☾", 30, mode.equals(current) ? primary : secondary, true);
            preview.setGravity(Gravity.CENTER); preview.setBackground(bg(MaterialYouPalette.surfaceContainerHigh(this)));
            item.addView(preview, new LinearLayout.LayoutParams(-1, dp(70)));
            TextView label = text(modes[i], 14, mode.equals(current) ? primary : foreground, true); label.setGravity(Gravity.CENTER); label.setPadding(0, dp(8), 0, dp(4)); item.addView(label);
            TextView selected = text(mode.equals(current) ? "●" : "○", 20, mode.equals(current) ? primary : secondary, false); selected.setGravity(Gravity.CENTER); item.addView(selected);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1); lp.setMargins(dp(4), 0, dp(4), 0); choices.addView(item, lp);
            item.setOnClickListener(v -> { prefs.edit().putString("theme", mode).apply(); applyTheme(mode); recreate(); });
        }

        LinearLayout general = card(root, surface); general.setPadding(dp(18), dp(8), dp(18), dp(8));
        row(general, "Language", "Choose the app language", () -> new AlertDialog.Builder(this)
                .setTitle("Language").setItems(new String[]{"System default", "English", "Bahasa Indonesia"}, (d, which) -> {
                    String tag = which == 1 ? "en" : which == 2 ? "id" : "";
                    AppCompatDelegate.setApplicationLocales(tag.isEmpty() ? LocaleListCompat.getEmptyLocaleList() : LocaleListCompat.forLanguageTags(tag));
                }).show());
        row(general, "Help", "Setup and troubleshooting", () -> new AlertDialog.Builder(this)
                .setTitle("Help").setMessage("Enable FluidOne in LSPosed and include One UI Home and System UI in the module scope. Restart those processes after changing the scope.")
                .setPositiveButton(android.R.string.ok, null).show());
        row(general, "About", "FluidOne · One UI motion controls", () -> new AlertDialog.Builder(this)
                .setTitle("About FluidOne").setMessage("FluidOne\nMaterial You interface for One UI animation controls.\n\nVersion 1.0")
                .setPositiveButton(android.R.string.ok, null).show());
        setContentView(root);
    }
    private void applyTheme(String mode) {
        AppCompatDelegate.setDefaultNightMode("light".equals(mode) ? AppCompatDelegate.MODE_NIGHT_NO
                : "dark".equals(mode) ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }
    private LinearLayout card(LinearLayout root, int color) {
        LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL); c.setPadding(dp(18), dp(18), dp(18), dp(18)); c.setBackground(bg(color));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.bottomMargin = dp(16); root.addView(c, lp); return c;
    }
    private void row(LinearLayout parent, String title, String summary, Runnable action) {
        LinearLayout r = new LinearLayout(this); r.setGravity(Gravity.CENTER_VERTICAL); r.setPadding(0, dp(15), 0, dp(15));
        LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL); col.addView(text(title, 17, MaterialYouPalette.onSurface(this), true));
        TextView sub = text(summary, 13, MaterialYouPalette.onSurfaceVariant(this), false); sub.setPadding(0, dp(3), 0, 0); col.addView(sub);
        r.addView(col, new LinearLayout.LayoutParams(0, -2, 1)); r.addView(text("›", 26, MaterialYouPalette.primary(this), false));
        r.setOnClickListener(v -> action.run()); parent.addView(r);
        View line = new View(this); line.setBackgroundColor(MaterialYouPalette.outline(this)); parent.addView(line, new LinearLayout.LayoutParams(-1, dp(1)));
    }
}
