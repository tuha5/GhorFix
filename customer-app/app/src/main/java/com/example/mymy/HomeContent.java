package com.example.mymy;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class HomeContent {

    public static class Banner {
        public final String line1, line2, tag, bgColor, accentColor, target;

        Banner(String line1, String line2, String tag, String bgColor, String accentColor, String target) {
            this.line1 = line1; this.line2 = line2; this.tag = tag;
            this.bgColor = bgColor; this.accentColor = accentColor; this.target = target;
        }
    }

    public static class Promo {
        public final String title, subtitle, ribbon, target, preset, terms;
        public final int oldPrice, price, promoPct;

        Promo(String title, String subtitle, int oldPrice, int price, String ribbon,
              String target, String preset, int promoPct, String terms) {
            this.title = title; this.subtitle = subtitle; this.oldPrice = oldPrice;
            this.price = price; this.ribbon = ribbon; this.target = target;
            this.preset = preset; this.promoPct = promoPct; this.terms = terms;
        }
    }

    public static class Card {
        public final String label, badge, target;

        Card(String label, String badge, String target) {
            this.label = label; this.badge = badge; this.target = target;
        }
    }

    public static class Section {
        public final String title, seeAllTarget;
        public final List<Card> cards;

        Section(String title, String seeAllTarget, Card... cards) {
            this.title = title; this.seeAllTarget = seeAllTarget;
            this.cards = Arrays.asList(cards);
        }
    }

    // target formats:  service:<name>   screen:pest   screen:ac   sheet:cleaning|health|handyman|laundry
    private static String s(String name) { return "service:" + name; }
    private static Card card(String label, String target) { return new Card(label, null, target); }
    private static Card card(String label, String badge, String target) { return new Card(label, badge, target); }

    // ================================================================ live content (from the server)

    private static List<Banner> liveBanners;
    private static List<Promo> livePromos;
    private static List<Section> liveSections;

    /** What Home shows: the server's content if it has arrived, otherwise the built-in defaults below */
    public static List<Banner> banners() { return liveBanners != null ? liveBanners : defaultBanners(); }
    public static List<Promo> promos() { return livePromos != null ? livePromos : defaultPromos(); }
    public static List<Section> sections() { return liveSections != null ? liveSections : defaultSections(); }

    private static String color(String v, String fallback) {
        return v != null && v.matches("^#[0-9A-Fa-f]{6}$") ? v : fallback;   // a bad colour must never crash Home
    }

    private static String str(JSONObject o, String key) {
        return o.isNull(key) ? null : o.optString(key, null);
    }

    /** Reads home_content.php's reply. A list is replaced only when the server sent that list. */
    public static void applyJson(JSONObject j) {
        if (j.has("banners")) {
            List<Banner> list = new ArrayList<>();
            JSONArray arr = j.optJSONArray("banners");
            for (int i = 0; arr != null && i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null || str(o, "target") == null) continue;
                list.add(new Banner(o.optString("line1"), o.optString("line2"), o.optString("tag"),
                        color(str(o, "bg"), "#312E81"), color(str(o, "accent"), "#FDE68A"),
                        str(o, "target")));
            }
            liveBanners = list.isEmpty() ? null : list;
        }

        if (j.has("promos")) {
            List<Promo> list = new ArrayList<>();
            JSONArray arr = j.optJSONArray("promos");
            for (int i = 0; arr != null && i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null || str(o, "target") == null) continue;
                list.add(new Promo(o.optString("title"), o.optString("subtitle"),
                        o.optInt("old_price"), o.optInt("price"), str(o, "ribbon"),
                        str(o, "target"), o.optString("preset"), o.optInt("promo_pct"),
                        o.optString("terms")));
            }
            livePromos = list;
        }

        if (j.has("sections")) {
            List<Section> list = new ArrayList<>();
            JSONArray arr = j.optJSONArray("sections");
            for (int i = 0; arr != null && i < arr.length(); i++) {
                JSONObject sec = arr.optJSONObject(i);
                if (sec == null) continue;
                List<Card> cards = new ArrayList<>();
                JSONArray ca = sec.optJSONArray("cards");
                for (int k = 0; ca != null && k < ca.length(); k++) {
                    JSONObject c = ca.optJSONObject(k);
                    if (c == null || str(c, "target") == null) continue;
                    cards.add(new Card(c.optString("label"), str(c, "badge"), str(c, "target")));
                }
                if (cards.isEmpty()) continue;
                list.add(new Section(sec.optString("title"), sec.optString("see_all"),
                        cards.toArray(new Card[0])));
            }
            liveSections = list.isEmpty() ? null : list;
        }
    }

    // ================================================================ built-in defaults
    // Used when the server cannot be reached and nothing has been saved yet.

    public static List<Banner> defaultBanners() {
        List<Banner> list = new ArrayList<>();
        list.add(new Banner("PET", "GROOMING", "৳50 OFF", "#312E81", "#FDE68A", s("Pet Grooming")));
        list.add(new Banner("HOME", "CLEANING", "৳50 OFF", "#4F46E5", "#FDE68A", s("Home Cleaning")));
        list.add(new Banner("AC", "SERVICE", "FROM ৳800", "#3730A3", "#FDE68A", "screen:ac"));
        list.add(new Banner("PEST", "CONTROL", "FAST & SAFE", "#1E1B4B", "#FDE68A", "screen:pest"));
        return list;
    }

    private static final String TERMS =
            "• The offer applies to the selected service only.\n"
                    + "• It cannot be combined with other offers.\n"
                    + "• Our team may end the offer at any time.";

    public static List<Promo> defaultPromos() {
        List<Promo> list = new ArrayList<>();
        list.add(new Promo("3 HOUR HOME\nCLEANING", "", 420, 315, "BUY 3\nGET 1\nFREE",
                s("Home Cleaning"), "Hours=3", 25, TERMS));
        list.add(new Promo("IMMUNITY\nBOOSTER", "3 Sessions", 0, 2999, null,
                s("Immunity Booster"), "Package=3 sessions", 0, TERMS));
        return list;
    }

    public static List<Section> defaultSections() {
        List<Section> list = new ArrayList<>();

        list.add(new Section("Cleaning", "sheet:cleaning",
                card("Home Cleaning", "৳50 OFF", s("Home Cleaning")),
                card("Furniture Cleaning", s("Furniture Cleaning")),
                card("Deep Cleaning", s("Deep Cleaning")),
                card("Shoe Cleaning", s("Shoe Cleaning")),
                card("Clothes Cleaning", s("Clothes Cleaning"))));

        list.add(new Section("Salon & Spa at Home", s("Salon & Spa at Home"),
                card("Women Salon at Home", s("Women Salon at Home")),
                card("Massage at Home", s("Massage at Home")),
                card("Hair Salon", s("Hair Salon"))));

        list.add(new Section("Handyman & Maintenance", "sheet:handyman",
                card("General Handyman & Repair", s("General Handyman & Repair")),
                card("Electrician", s("Electrician")),
                card("Plumber & Sanitary Work", s("Plumber & Sanitary Work")),
                card("Home Painting", s("Home Painting")),
                card("Carpenter & Furniture Repair", s("Carpenter & Furniture Repair"))));

        list.add(new Section("Health at Home", "sheet:health",
                card("Doctor Consultation", s("Doctor Consultation")),
                card("Lab Tests at Home", s("Lab Tests at Home")),
                card("Nursing Care", s("Nursing Care")),
                card("Physiotherapy", s("Physiotherapy")),
                card("Immunity Booster", s("Immunity Booster"))));

        list.add(new Section("AC Cleaning & Repair", "screen:ac",
                card("AC Cleaning", "screen:ac"),
                card("AC Maintenance", "screen:ac"),
                card("AC Repair", "screen:ac")));

        list.add(new Section("Pest Control & Gardening", "screen:pest",
                card("Cockroaches", "screen:pest"),
                card("Termites", "screen:pest"),
                card("Mosquito", "screen:pest"),
                card("Garden Care", "screen:pest"),
                card("Rooftop Garden", "screen:pest")));

        list.add(new Section("Laundry & Dry Cleaning", "sheet:laundry",
                card("Wash & Iron", s("Wash & Iron")),
                card("Ironing Only", s("Ironing Only")),
                card("Dry Cleaning", s("Dry Cleaning (Suit, Panjabi, Saree)"))));

        return list;
    }
}