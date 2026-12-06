package com.example.mymy;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

/** Local saved addresses. Swap the internals for API calls later; callers stay the same. */
public class AddressStore {

    public static class Item {
        public String label, address;
        Item(String l, String a) { label = l; address = a; }
    }

    private static final String PREFS = "saved_addresses";
    private static final String KEY = "list";

    public static List<Item> list(Context c) {
        List<Item> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(prefs(c).getString(KEY, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                out.add(new Item(o.optString("label"), o.optString("address")));
            }
        } catch (Exception ignored) { }
        return out;
    }

    public static void add(Context c, String label, String address) {
        List<Item> items = list(c);
        items.add(new Item(label, address));
        save(c, items);
    }

    public static void remove(Context c, int index) {
        List<Item> items = list(c);
        if (index >= 0 && index < items.size()) {
            items.remove(index);
            save(c, items);
        }
    }

    private static void save(Context c, List<Item> items) {
        JSONArray arr = new JSONArray();
        try {
            for (Item it : items) {
                arr.put(new JSONObject().put("label", it.label).put("address", it.address));
            }
        } catch (Exception ignored) { }
        prefs(c).edit().putString(KEY, arr.toString()).apply();
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}