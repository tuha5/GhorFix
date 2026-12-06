package com.example.mymy;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

/** Loads Home content from the server, keeps a saved copy, and falls back to the built-in content. */
public class HomeRepository {

    private static final String PREFS = "home_cache";
    private static final long MIN_GAP_MS = 60_000;   // don't call the server more than once a minute
    private static long lastFetch = 0;

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** Call once at startup, before Home is built: uses the copy saved last time */
    public static void loadCached(Context c) {
        String saved = prefs(c).getString("json", null);
        if (saved == null) return;
        try {
            HomeContent.applyJson(new JSONObject(saved));
        } catch (Exception ignored) { /* bad cache: built-in content is used */ }
    }

    /** Asks the server for newer content. onChanged runs (on the main thread) only if something changed. */
    public static void refresh(Context c, Runnable onChanged) {
        long now = System.currentTimeMillis();
        if (now - lastFetch < MIN_GAP_MS) return;
        lastFetch = now;

        final Context app = c.getApplicationContext();
        String version = prefs(app).getString("version", "");

        ApiClient.post(app, "home_content.php", ApiClient.body("if_version", version),
                new ApiClient.Callback() {
                    @Override
                    public void onSuccess(JSONObject r) {
                        if (r.optBoolean("unchanged")) return;
                        try {
                            HomeContent.applyJson(r);
                            prefs(app).edit()
                                    .putString("json", r.toString())
                                    .putString("version", r.optString("version"))
                                    .apply();
                            onChanged.run();
                        } catch (Exception ignored) { }
                    }

                    @Override
                    public void onError(String message, int statusCode) {
                        // Offline or server down: keep showing what we have, no error for the user
                    }
                });
    }
}