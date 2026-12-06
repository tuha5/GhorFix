package com.example.mymy;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class NotificationStore {

    private static final NotificationStore INSTANCE = new NotificationStore();
    public static NotificationStore get() { return INSTANCE; }

    private final List<AppNotification> items = new ArrayList<>();
    private long localId = -1;
    private int unread = 0;

    private NotificationStore() {}

    public List<AppNotification> getAll() {
        List<AppNotification> copy = new ArrayList<>(items);
        Collections.sort(copy, (a, b) -> Long.compare(b.timeMillis, a.timeMillis));
        return copy;
    }

    public int unreadCount() { return unread; }

    /** One call per screen open — fetches the real list. Keeps whatever is cached if the call fails. */
    public void refresh(Context ctx, Runnable onDone) {
        ApiClient.post(ctx, "notifications_list.php", ApiClient.body(), new ApiClient.Callback() {
            @Override public void onSuccess(JSONObject r) {
                items.clear();
                JSONArray arr = r.optJSONArray("items");
                for (int i = 0; arr != null && i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o != null) items.add(AppNotification.fromJson(o));
                }
                unread = r.optInt("unread");
                if (onDone != null) onDone.run();
            }
            @Override public void onError(String message, int statusCode) {
                if (onDone != null) onDone.run();
            }
        });
    }

    /** Local-only notice for something that just happened in this session (e.g. "Booking cancelled"). */
    public void add(AppNotification.Type type, String title, String message) {
        items.add(0, new AppNotification(localId--, type, title, message, System.currentTimeMillis(), false));
        unread++;
    }

    public void markRead(Context ctx, AppNotification n) {
        if (n.read) return;
        n.read = true;
        recount();
        if (n.id < 0) return;                     // local-only item: nothing to tell the server
        ApiClient.post(ctx, "notifications_read.php", ApiClient.body("id", n.id), new ApiClient.Callback() {
            @Override public void onSuccess(JSONObject r) {}
            @Override public void onError(String message, int statusCode) {}
        });
    }

    public void markAllRead(Context ctx) {
        for (AppNotification n : items) n.read = true;
        unread = 0;
        ApiClient.post(ctx, "notifications_read.php", ApiClient.body("all", true), new ApiClient.Callback() {
            @Override public void onSuccess(JSONObject r) {}
            @Override public void onError(String message, int statusCode) {}
        });
    }

    public void remove(AppNotification n) { items.remove(n); recount(); }
    public void restore(AppNotification n) { items.add(n); recount(); }

    private void recount() {
        int n = 0;
        for (AppNotification a : items) if (!a.read) n++;
        unread = n;
    }
}