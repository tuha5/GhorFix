package com.example.mymy;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.widget.ImageView;

import java.util.Locale;

public class ImageHelper {

    /** "Salon & Spa at Home" -> "salon_and_spa_at_home" */
    public static String slug(String text) {
        if (text == null) return "";
        String s = text.toLowerCase(Locale.ROOT).replace("&", " and ");
        s = s.replaceAll("[^a-z0-9]+", "_");
        return s.replaceAll("^_+|_+$", "");
    }

    /** Remembers how the placeholder looked, so recycled list items can go back to it */
    private static class Original {
        final int l, t, r, b;
        final ImageView.ScaleType type;
        final Drawable drawable;
        final float alpha;

        Original(ImageView iv) {
            l = iv.getPaddingLeft(); t = iv.getPaddingTop();
            r = iv.getPaddingRight(); b = iv.getPaddingBottom();
            type = iv.getScaleType();
            drawable = iv.getDrawable();
            alpha = iv.getAlpha();
        }

        void restore(ImageView iv) {
            iv.setPadding(l, t, r, b);
            iv.setScaleType(type);
            iv.setImageDrawable(drawable);
            iv.setAlpha(alpha);
        }
    }

    /**
     * Tries prefix + slug(label) for each label in order and shows the first drawable found.
     * If none exists, the original placeholder stays. Returns true if an image was found.
     */
    public static boolean load(ImageView iv, ImageView.ScaleType type, String prefix, String... labels) {
        Object tag = iv.getTag();
        Original original;
        if (tag instanceof Original) {
            original = (Original) tag;
        } else {
            original = new Original(iv);
            iv.setTag(original);
        }

        Context c = iv.getContext();
        for (String label : labels) {
            if (label == null) continue;
            int res = c.getResources().getIdentifier(prefix + slug(label), "drawable", c.getPackageName());
            if (res != 0) {
                iv.setPadding(0, 0, 0, 0);
                iv.setAlpha(1f);
                iv.setScaleType(type);
                iv.setImageResource(res);
                return true;
            }
        }
        original.restore(iv);
        return false;
    }
    /**
     * Shows the photo img_<name> if it exists. Otherwise shows the given icon, tinted.
     * Fixes the slot's padding either way, so recycled list rows always look right.
     */
    public static boolean loadOrIcon(ImageView iv, ImageView.ScaleType photoScale,
                                     int iconRes, int iconPadDp, int tint,
                                     String prefix, String... labels) {
        Context c = iv.getContext();
        for (String label : labels) {
            if (label == null) continue;
            int res = c.getResources().getIdentifier(prefix + slug(label), "drawable", c.getPackageName());
            if (res != 0) {
                iv.setPadding(0, 0, 0, 0);
                iv.setAlpha(1f);
                iv.clearColorFilter();
                iv.setScaleType(photoScale);
                iv.setImageResource(res);
                return true;
            }
        }
        int pad = Math.round(iconPadDp * c.getResources().getDisplayMetrics().density);
        iv.setPadding(pad, pad, pad, pad);
        iv.setAlpha(1f);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setImageResource(iconRes);
        iv.setColorFilter(tint);
        return false;
    }
}