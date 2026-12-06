package com.example.mymymanager;

import android.content.Context;
import android.view.View;
import android.widget.Toast;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Calendar;

/** Small helpers used by every screen */
public class Ui {

    /**
     * Android 15+ draws apps edge to edge (under the status bar and navigation bar).
     * Simple version: pads the whole screen. Use it when the root has a plain background.
     */
    public static void edgeToEdge(View root) {
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
    }

    /**
     * Version for screens with a coloured header: the header grows under the status bar
     * (so the colour reaches the top of the screen) and the bottom view stays above the navigation bar.
     */
    public static void edgeToEdge(View root, View header, View bottomView) {
        final int hl = header.getPaddingLeft(), ht = header.getPaddingTop(),
                hr = header.getPaddingRight(), hb = header.getPaddingBottom();
        final int bl = bottomView.getPaddingLeft(), bt = bottomView.getPaddingTop(),
                br = bottomView.getPaddingRight(), bb = bottomView.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            header.setPadding(hl + bars.left, ht + bars.top, hr + bars.right, hb);
            bottomView.setPadding(bl + bars.left, bt, br + bars.right, bb + bars.bottom);
            return insets;
        });
    }

    public static int dp(Context c, int value) {
        return Math.round(value * c.getResources().getDisplayMetrics().density);
    }

    public static String greeting() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour < 12) return "Good morning";
        if (hour < 17) return "Good afternoon";
        return "Good evening";
    }

    public static String initial(String name) {
        if (name == null || name.trim().isEmpty()) return "?";
        return name.trim().substring(0, 1).toUpperCase();
    }

    public static void toast(Context c, String message) {
        Toast.makeText(c, message, Toast.LENGTH_SHORT).show();
    }
}
