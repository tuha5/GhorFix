package com.example.mymy;

import org.json.JSONObject;

public class WalletEntry {
    public final int amount;
    public final String type, note, date;

    public WalletEntry(int amount, String type, String note, String date) {
        this.amount = amount;
        this.type = type;
        this.note = note;
        this.date = date;
    }

    public static WalletEntry fromJson(JSONObject o) {
        return new WalletEntry(o.optInt("amount"), o.optString("type"), o.optString("note"), o.optString("date"));
    }
}