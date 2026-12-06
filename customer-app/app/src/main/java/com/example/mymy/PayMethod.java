package com.example.mymy;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** One payment option shown at checkout. The list comes from payment_methods.php. */
public class PayMethod {

    public final String code;        // cash, bkash, nagad, card
    public final String title, note;
    public final boolean enabled;    // false = shown greyed out ("Coming soon")
    public final boolean manual;     // true = the user sends money and enters a transaction ID
    public final int reward;         // wallet credit (taka) for paying now, 0 = none

    public PayMethod(String code, String title, String note, boolean enabled, boolean manual, int reward) {
        this.code = code;
        this.title = title;
        this.note = note;
        this.enabled = enabled;
        this.manual = manual;
        this.reward = reward;
    }

    /** The value bookings_create.php expects in payment_method */
    public String apiName() {
        switch (code) {
            case "bkash": return "bKash";
            case "nagad": return "Nagad";
            case "card":  return "Card";
            default:      return "Cash";
        }
    }

    public static PayMethod fromJson(JSONObject o) {
        return new PayMethod(o.optString("code"), o.optString("title"), o.optString("note"),
                o.optBoolean("enabled"), o.optBoolean("manual"), o.optInt("reward"));
    }

    /** Shown until the server answers (or if it can't be reached): only Cash is usable */
    public static List<PayMethod> offline(String otherNote) {
        List<PayMethod> list = new ArrayList<>();
        list.add(new PayMethod("cash", "Cash after service", "Pay the worker after the service is done", true, false, 0));
        list.add(new PayMethod("bkash", "bKash", otherNote, false, true, 0));
        list.add(new PayMethod("nagad", "Nagad", otherNote, false, true, 0));
        list.add(new PayMethod("card", "Card", otherNote, false, false, 0));
        return list;
    }
}