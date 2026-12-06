package com.example.mymy;

import org.json.JSONObject;

public class AppNotification {

    public enum Type { BOOKING, PAYMENT, REWARD, OFFER, SYSTEM }

    public final long id;                // negative = added locally this session, never synced
    public final Type type;
    public final String title;
    public final String message;
    public final long timeMillis;
    public boolean read;

    public AppNotification(long id, Type type, String title, String message,
                           long timeMillis, boolean read) {
        this.id = id;
        this.type = type;
        this.title = title;
        this.message = message;
        this.timeMillis = timeMillis;
        this.read = read;
    }

    public static AppNotification fromJson(JSONObject o) {
        Type t;
        switch (o.optString("type")) {
            case "payment": t = Type.PAYMENT; break;
            case "reward":  t = Type.REWARD; break;
            case "offer":   t = Type.OFFER; break;
            case "booking": t = Type.BOOKING; break;
            default:        t = Type.SYSTEM;
        }
        return new AppNotification(o.optLong("id"), t, o.optString("title"), o.optString("body"),
                o.optLong("ts") * 1000L, o.optBoolean("read"));
    }
}