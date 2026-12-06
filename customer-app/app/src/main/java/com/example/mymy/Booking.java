package com.example.mymy;

import org.json.JSONObject;

import java.util.Locale;

public class Booking {

    public enum Status { UPCOMING, COMPLETED, CANCELLED }

    public final String id;              // booking code, e.g. #BK1042
    public final String service;
    public final String address;
    public final int price;
    public final String paymentMethod;
    public final boolean paid;
    public final String worker;          // null until a worker is assigned

    public int dbId;                     // row id on the server
    public String details = "";
    public Status status;
    public long timeMillis;
    public int rating;                   // 0 = not rated yet
    public String cancelReason;

    public Booking(String id, String service, String address, int price,
                   String paymentMethod, boolean paid, String worker,
                   Status status, long timeMillis) {
        this.id = id;
        this.service = service;
        this.address = address;
        this.price = price;
        this.paymentMethod = paymentMethod;
        this.paid = paid;
        this.worker = worker;
        this.status = status;
        this.timeMillis = timeMillis;
    }

    public static Booking fromJson(JSONObject o) {
        Status st;
        try {
            st = Status.valueOf(o.optString("status", "upcoming").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            st = Status.UPCOMING;
        }
        Booking b = new Booking(
                o.optString("code"),
                o.optString("service"),
                o.optString("address"),
                o.optInt("price"),
                o.optString("payment_method", "Cash"),
                "paid".equals(o.optString("payment_status")),
                o.isNull("worker") ? null : o.optString("worker"),
                st,
                o.optLong("scheduled_ts") * 1000L);
        b.dbId = o.optInt("id");
        b.details = o.optString("details");
        b.rating = o.optInt("rating");
        return b;
    }
}