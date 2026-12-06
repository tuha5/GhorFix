package com.example.mymymanager;

import android.content.Context;
import android.content.Intent;
import com.android.volley.DefaultRetryPolicy;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;

/** Same style as the customer app's ApiClient. Talks to the same /API/ folder. */
public class ApiClient {

    // Same server folder as the customer app (keep the trailing slash)
    public static final String BASE_URL = "https://academy.geniuszoo.com/API/";

    public interface Callback {
        void onSuccess(JSONObject response);
        void onError(String message, int statusCode);
    }

    private static RequestQueue queue;

    private static RequestQueue queue(Context c) {
        if (queue == null) queue = Volley.newRequestQueue(c.getApplicationContext());
        return queue;
    }

    /** ApiClient.body("phone", phone, "password", password) */
    public static JSONObject body(Object... keyValues) {
        JSONObject o = new JSONObject();
        try {
            for (int i = 0; i + 1 < keyValues.length; i += 2) {
                o.put(String.valueOf(keyValues[i]), keyValues[i + 1]);
            }
        } catch (JSONException ignored) { }
        return o;
    }

    public static void post(Context ctx, String endpoint, JSONObject body, Callback cb) {
        final Context app = ctx.getApplicationContext();

//        // ===== OFFLINE TEST (START) =====
//        if (LoginActivity.OFFLINE_TOKEN.equals(Session.token(app))) {
//            cb.onError("Offline test mode: no server", -1);
//            return;
//        }
//        // ===== OFFLINE TEST (END) =====

        // Attach the staff token automatically
        try {
            String token = Session.token(app);
            if (token != null && !body.has("token")) body.put("token", token);
        } catch (JSONException ignored) { }

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.POST, BASE_URL + endpoint, body,
                response -> {
                    if (response.optBoolean("ok", false)) {
                        cb.onSuccess(response);
                    } else {
                        cb.onError(response.optString("message", "Something went wrong"), 200);
                    }
                },
                error -> {
                    int code = error.networkResponse != null ? error.networkResponse.statusCode : -1;
                    String message = "Cannot reach the server. Check your internet connection.";

                    if (error.networkResponse != null && error.networkResponse.data != null) {
                        try {
                            String raw = new String(error.networkResponse.data, StandardCharsets.UTF_8);
                            message = new JSONObject(raw).optString("message", "Server error (" + code + ")");
                        } catch (Exception e) {
                            message = "Server error (" + code + ")";
                        }
                    }

                    // Token expired or invalid: back to the login screen
                    if (code == 401) {
                        Session.clear(app);
                        Intent i = new Intent(app, LoginActivity.class);
                        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        app.startActivity(i);
                    }
                    cb.onError(message, code);
                });

        // 15 s timeout and NO automatic retry, so a slow connection can never repeat an action twice
        request.setRetryPolicy(new DefaultRetryPolicy(15000, 0, 1f));
        queue(ctx).add(request);
    }
}
