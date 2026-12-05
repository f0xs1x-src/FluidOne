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
import android.content.Intent;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import io.github.f0xs1x.fluidone.R;

/**
 * Real Material 3 {@link BottomNavigationView}, persistent across all four screens, plus a
 * horizontal swipe gesture that moves to the adjacent tab - the standard "bottom nav +
 * swipeable pages" pattern used by most Material You apps.
 *
 * <p>Like {@link LsposedStatusDialog}, {@link #attach} drops the nav bar into an existing
 * Activity's own content root at the end of {@code onCreate} rather than restructuring the
 * activity, so each screen's existing logic is untouched. The swipe gesture is wired
 * separately: each Activity overrides {@code dispatchTouchEvent} and forwards every event to
 * the detector from {@link #createSwipeDetector}, since that is the one place guaranteed to
 * see a gesture no matter which child view (a switch, a slider, a card row...) is under the
 * finger. Usage in each Activity:</p>
 * <pre>{@code
 * private GestureDetector swipeDetector;
 * // ...in onCreate, after BottomNavBar.attach(this, N):
 * swipeDetector = BottomNavBar.createSwipeDetector(this, N);
 * // ...as a normal override on the Activity itself:
 * @Override
 * public boolean dispatchTouchEvent(MotionEvent ev) {
 *     if (swipeDetector != null) swipeDetector.onTouchEvent(ev);
 *     return super.dispatchTouchEvent(ev);
 * }
 * }</pre>
 */
public final class BottomNavBar {

    /** Screens in left-to-right tab order; also the order swipe gestures cycle through. */
    private static final Class<?>[] SCREENS = {
            MainActivity.class,
            GenieAnimationActivity.class,
            HomeWallpaperAnimActivity.class,
            NoTargetCloseActivity.class,
    };

    private static final int[] MENU_IDS = {
            R.id.nav_home, R.id.nav_genie, R.id.nav_wallpaper, R.id.nav_no_target,
    };

    private static final int MIN_FLING_DISTANCE_DP = 60;
    private static final int MIN_FLING_VELOCITY_DP = 200;

    private BottomNavBar() {}

    /** Call at the end of {@code onCreate}; {@code screenIndex} matches the {@link #SCREENS} order. */
    public static void attach(Activity activity, int screenIndex) {
        ViewGroup root = activity.findViewById(android.R.id.content);
        if (root == null || root.getChildCount() == 0) {
            return;
        }

        BottomNavigationView nav = new BottomNavigationView(activity);
        nav.inflateMenu(R.menu.bottom_nav_menu);
        nav.setSelectedItemId(MENU_IDS[screenIndex]);
        nav.setOnItemSelectedListener(item -> {
            int target = indexOf(item.getItemId());
            if (target < 0 || target == screenIndex) {
                return true;
            }
            navigateTo(activity, target, target > screenIndex);
            return true;
        });

        FrameLayout.LayoutParams navLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        navLp.gravity = Gravity.BOTTOM;
        root.addView(nav, navLp);

        // Keep the existing page content from being covered by the bar we just dropped in.
        // A global-layout listener (rather than a plain post()) guarantees nav.getHeight() is
        // already measured by the time we read it, avoiding a race on the first frame.
        View content = root.getChildAt(0);
        int originalBottomPadding = content.getPaddingBottom();
        nav.getViewTreeObserver().addOnGlobalLayoutListener(
                new android.view.ViewTreeObserver.OnGlobalLayoutListener() {
                    @Override
                    public void onGlobalLayout() {
                        if (nav.getHeight() == 0) {
                            return;
                        }
                        nav.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                        content.setPadding(
                                content.getPaddingLeft(),
                                content.getPaddingTop(),
                                content.getPaddingRight(),
                                originalBottomPadding + nav.getHeight());
                    }
                });

    }

    private static int indexOf(int menuId) {
        for (int i = 0; i < MENU_IDS.length; i++) {
            if (MENU_IDS[i] == menuId) {
                return i;
            }
        }
        return -1;
    }

    private static void navigateTo(Activity activity, int targetIndex, boolean forward) {
        activity.startActivity(new Intent(activity, SCREENS[targetIndex])
                .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT));
        activity.overridePendingTransition(
                forward ? android.R.anim.slide_in_left : android.R.anim.fade_in,
                forward ? android.R.anim.fade_out : android.R.anim.slide_out_right);
        activity.finish();
    }

    /**
     * Builds a {@link GestureDetector} that moves to the adjacent tab on a clear left/right
     * fling. The caller must feed it every touch event via its own
     * {@code Activity.dispatchTouchEvent(MotionEvent)} override (see {@link #attach}'s
     * Javadoc) - that is the only hook that is guaranteed to see a gesture regardless of which
     * child view (a switch, a slider, a card row...) happens to sit under the finger, so the
     * swipe works reliably anywhere on the page instead of only over "empty" background.
     */
    public static GestureDetector createSwipeDetector(Activity activity, int screenIndex) {
        float density = activity.getResources().getDisplayMetrics().density;
        int minDistance = Math.round(MIN_FLING_DISTANCE_DP * density);
        int minVelocity = Math.round(MIN_FLING_VELOCITY_DP * density);

        return new GestureDetector(activity, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onFling(
                    MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
                if (e1 == null) {
                    return false;
                }
                float dx = e2.getRawX() - e1.getRawX();
                float dy = e2.getRawY() - e1.getRawY();
                if (Math.abs(dx) <= Math.abs(dy)
                        || Math.abs(dx) <= minDistance
                        || Math.abs(velocityX) <= minVelocity) {
                    return false;
                }
                // Swipe left (negative dx) -> move forward to the next tab, like paging right.
                int target = dx < 0 ? screenIndex + 1 : screenIndex - 1;
                if (target < 0 || target >= SCREENS.length) {
                    return false;
                }
                navigateTo(activity, target, dx < 0);
                return true;
            }
        });
    }
}
