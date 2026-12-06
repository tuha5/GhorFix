package com.example.mymy;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

import java.util.ArrayList;

public class Session {

    private static final String PREFS = "session";

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static String token(Context c) {
        return prefs(c).getString("token", null);
    }

    public static boolean isLoggedIn(Context c) {
        String t = token(c);
        return t != null && !t.isEmpty();
    }

    /** Call with the JSON returned by login.php / register.php */
    public static void save(Context c, JSONObject response) {
        prefs(c).edit().putString("token", response.optString("token")).apply();

        JSONObject u = response.optJSONObject("user");
        if (u != null) {
            c.getApplicationContext()
                    .getSharedPreferences(EditProfileActivity.PREFS, Context.MODE_PRIVATE).edit()
                    .putString(EditProfileActivity.KEY_FIRST, u.optString("first_name"))
                    .putString(EditProfileActivity.KEY_LAST, u.optString("last_name"))
                    .putString(EditProfileActivity.KEY_EMAIL, u.optString("email"))
                    .putString(EditProfileActivity.KEY_ADDRESS, u.optString("address"))
                    .putString(EditProfileActivity.KEY_PHONE, u.optString("phone"))
                    .apply();
        }
    }

    public static void clear(Context c) {
        prefs(c).edit().clear().apply();
        c.getApplicationContext()
                .getSharedPreferences(EditProfileActivity.PREFS, Context.MODE_PRIVATE)
                .edit().clear().apply();
        BookingRepository.get().setAll(new ArrayList<>());
    }
}