package io.github.f0xs1x.fluidone.settings;

import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

/** Minimal Material You landing page. */
public final class MainActivity extends AppCompatActivity {
    private int dp(float v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }
    private TextView label(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD); return t;
    }
    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d;
    }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(MaterialYouPalette.background(this));
        getWindow().setNavigationBarColor(MaterialYouPalette.background(this));
        FrameLayout root = new FrameLayout(this); root.setBackgroundColor(MaterialYouPalette.background(this));
        LinearLayout page = new LinearLayout(this); page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(34), dp(20), dp(24));
        FrameLayout.LayoutParams pageLp = new FrameLayout.LayoutParams(-1, -1); root.addView(page, pageLp);

        LinearLayout top = new LinearLayout(this); top.setGravity(Gravity.CENTER_VERTICAL);
        TextView brand = label("FluidOne", 32, MaterialYouPalette.onSurface(this), true);
        top.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
        TextView gear = label("⚙", 25, MaterialYouPalette.onSurface(this), false);
        gear.setGravity(Gravity.CENTER); gear.setBackground(shape(MaterialYouPalette.surfaceContainer(this), 18));
        top.addView(gear, new LinearLayout.LayoutParams(dp(52), dp(52)));
        gear.setOnClickListener(v -> startActivity(new Intent(this, AppSettingsActivity.class)));
        page.addView(top);

        TextView welcome = label("Make every transition feel\nmore fluid.", 17, MaterialYouPalette.onSurfaceVariant(this), false);
        welcome.setPadding(0, dp(10), 0, dp(34)); page.addView(welcome);

        TextView section = label("YOUR WORKSPACE", 12, MaterialYouPalette.onSurfaceVariant(this), true);
        section.setLetterSpacing(.12f); section.setPadding(dp(4), 0, 0, dp(12)); page.addView(section);

        LinearLayout card = new LinearLayout(this); card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(20), dp(20), dp(18), dp(20)); card.setBackground(shape(MaterialYouPalette.surfaceContainer(this), 28));
        LinearLayout icon = new LinearLayout(this); icon.setGravity(Gravity.CENTER);
        icon.setBackground(shape(MaterialYouPalette.primaryContainer(this), 20));
        TextView glyph = label("✦", 30, MaterialYouPalette.onPrimaryContainer(this), true); icon.addView(glyph);
        card.addView(icon, new LinearLayout.LayoutParams(dp(68), dp(68)));
        LinearLayout words = new LinearLayout(this); words.setOrientation(LinearLayout.VERTICAL); words.setPadding(dp(16), 0, 0, 0);
        words.addView(label("Launcher Settings", 20, MaterialYouPalette.onSurface(this), true));
        TextView desc = label("Animations · Motion · Display", 12, MaterialYouPalette.onSurfaceVariant(this), false);
        desc.setPadding(0, dp(5), 0, 0); words.addView(desc);
        card.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
        TextView arrow = label("›", 30, MaterialYouPalette.primary(this), false); card.addView(arrow);
        card.setForeground(getDrawable(android.R.drawable.list_selector_background));
        card.setOnClickListener(v -> startActivity(new Intent(this, LauncherSettingsActivity.class)));
        page.addView(card);

        TextView footer = label("FLUIDONE  •  MATERIAL YOU", 10, MaterialYouPalette.onSurfaceVariant(this), true);
        footer.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams footerLp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        footerLp.bottomMargin = dp(10); root.addView(footer, footerLp);
        setContentView(root);

        // Verify LSPosed access off the UI thread before exposing settings. Retried briefly so a
        // heartbeat that lands a moment after launch doesn't trigger a false popup.
        java.util.concurrent.Executors.newSingleThreadExecutor().execute(() -> {
            ModulePrefs.openStore(this);
            boolean available = LsposedStatusDialog.hasLsposedAccess(this);
            for (int i = 0; i < 3 && !available; i++) {
                try { Thread.sleep(600); } catch (InterruptedException e) { break; }
                available = LsposedStatusDialog.hasLsposedAccess(this);
            }
            final boolean ok = available;
            runOnUiThread(() -> {
                if (!ok && !isFinishing() && !isDestroyed()) {
                    LsposedStatusDialog.showAndExit(this);
                }
            });
        });
    }
}
