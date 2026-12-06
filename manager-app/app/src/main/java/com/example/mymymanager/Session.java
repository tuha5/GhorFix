package com.example.mymymanager;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONObject;

/** Saves the staff login on the phone: token + who they are + their role */
public class Session {

    public static final String ROLE_OWNER = "owner";
    public static final String ROLE_MANAGER = "manager";
    public static final String ROLE_WORKER = "worker";

    private static final String PREFS = "staff_session";

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static String token(Context c) { return prefs(c).getString("token", null); }
    public static String role(Context c) { return prefs(c).getString("role", ""); }
    public static String name(Context c) { return prefs(c).getString("name", ""); }
    public static String phone(Context c) { return prefs(c).getString("phone", ""); }
    public static String category(Context c) { return prefs(c).getString("category", ""); }
    public static int staffId(Context c) { return prefs(c).getInt("id", 0); }

    public static boolean isLoggedIn(Context c) {
        String t = token(c);
        return t != null && !t.isEmpty();
    }

    /** Call with the JSON returned by staff_login.php */
    public static void save(Context c, JSONObject response) {
        prefs(c).edit().putString("token", response.optString("token")).apply();
        saveProfile(c, response.optJSONObject("staff"));
    }

    /** Updates name / role / category only (used with staff_me.php, which has no token in it) */
    public static void saveProfile(Context c, JSONObject staff) {
        if (staff == null) return;
        prefs(c).edit()
                .putInt("id", staff.optInt("id"))
                .putString("name", staff.optString("name"))
                .putString("phone", staff.optString("phone"))
                .putString("role", staff.optString("role"))
                .putString("category", staff.optString("category"))
                .apply();
    }

    public static void clear(Context c) {
        prefs(c).edit().clear().apply();
    }
}
