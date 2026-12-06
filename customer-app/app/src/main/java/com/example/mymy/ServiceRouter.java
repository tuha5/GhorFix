package com.example.mymy;

import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

public class ServiceRouter {

    public static void open(Context c, String target, String preset, int promoPct) {
        if (target == null || target.isEmpty()) {
            Toast.makeText(c, "This service is not available yet", Toast.LENGTH_SHORT).show();
            return;
        }

        if (target.startsWith("service:")) {
            String name = target.substring("service:".length());
            if ((preset != null && !preset.isEmpty()) || promoPct > 0) {
                ServiceBookingActivity.openWithOffer(c, name, preset, promoPct);
            } else {
                ServiceBookingActivity.open(c, name);
            }
        } else if (target.equals("screen:pest")) {
            c.startActivity(new Intent(c, PestGardeningActivity.class));
        } else if (target.equals("screen:ac")) {
            // Use YOUR AC screen's real class name (earlier it was AcServiceActivity)
            c.startActivity(new Intent(c, AcServiceActivity.class));
        } else {
            // Unknown target: tell the user instead of doing nothing
            Toast.makeText(c, "Coming soon", Toast.LENGTH_SHORT).show();
        }
    }
}