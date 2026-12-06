package com.example.mymy;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** All service options and sample BDT prices live here. Edit freely. */
public class ServiceCatalog {

    public static class Option {
        public final String label;
        public final int add;          // taka added to the price
        public final double mult;      // multiplier (e.g. number of cleaners)
        public int discountPct = 0;
        public String badge = null;
        public String[] bullets = null;

        Option(String label, int add, double mult) {
            this.label = label;
            this.add = add;
            this.mult = mult;
        }

        Option badge(String b) { badge = b; return this; }
        Option discount(int pct) { discountPct = pct; return this; }
        Option bullets(String... b) { bullets = b; return this; }
    }

    public static class Section {
        public final String key, title;
        public final boolean cards;
        public final List<Option> options = new ArrayList<>();
        public String hint = null;
        public int defaultIndex = 0;

        Section(String key, String title, boolean cards, Option... opts) {
            this.key = key;
            this.title = title;
            this.cards = cards;
            for (Option o : opts) options.add(o);
        }

        Section hint(String h) { hint = h; return this; }
        Section start(int i) { defaultIndex = i; return this; }
    }

    public static class Config {
        public final String name;
        public final int base;
        public final List<Section> sections = new ArrayList<>();
        public String rating = "4.7/5";            // sample values
        public String bookings = "10k bookings";   // sample values

        Config(String name, int base) {
            this.name = name;
            this.base = base;
        }

        Config with(Section s) { sections.add(s); return this; }

        public int subtotal(int[] sel) {
            double sum = base;
            double mult = 1;
            for (int i = 0; i < sections.size(); i++) {
                Option o = sections.get(i).options.get(sel[i]);
                sum += o.add;
                mult *= o.mult;
            }
            return (int) Math.round(sum * mult);
        }

        public int discountPct(int[] sel) {
            int d = 0;
            for (int i = 0; i < sections.size(); i++) {
                d += sections.get(i).options.get(sel[i]).discountPct;
            }
            return d;
        }

        public int total(int[] sel) {
            return (int) Math.round(subtotal(sel) * (100 - discountPct(sel)) / 100.0);
        }
    }

    // ---------------------------------------------------------------- helpers

    private static Option plus(String label, int add) { return new Option(label, add, 1.0); }
    private static Option times(String label, double mult) { return new Option(label, 0, mult); }
    private static Section chips(String key, String title, Option... o) { return new Section(key, title, false, o); }
    private static Section cards(String key, String title, Option... o) { return new Section(key, title, true, o); }

    public static int parsePrice(String price) {
        try {
            return Integer.parseInt(price.replace(",", "").trim());
        } catch (Exception e) {
            return 800;
        }
    }
    public static Config fromJson(String name, org.json.JSONObject r) {
        Config c = new Config(name, r.optInt("base", 0));
        org.json.JSONArray secs = r.optJSONArray("sections");
        for (int s = 0; secs != null && s < secs.length(); s++) {
            org.json.JSONObject sj = secs.optJSONObject(s);
            if (sj == null) continue;
            org.json.JSONArray optsJ = sj.optJSONArray("options");
            java.util.List<Option> opts = new java.util.ArrayList<>();
            for (int o = 0; optsJ != null && o < optsJ.length(); o++) {
                org.json.JSONObject oj = optsJ.optJSONObject(o);
                if (oj == null) continue;
                Option opt = new Option(oj.optString("label", ""), oj.optInt("add", 0), oj.optDouble("mult", 1.0));
                opt.discountPct = oj.optInt("discountPct", 0);
                if (oj.has("badge") && !oj.isNull("badge")) opt.badge = oj.optString("badge");
                opts.add(opt);
            }
            Section section = new Section("s" + s, sj.optString("title", ""), sj.optBoolean("cards", false),
                    opts.toArray(new Option[0]));
            if (sj.has("hint") && !sj.isNull("hint")) section.hint(sj.optString("hint"));
            c.with(section);
        }
        return c;
    }

    // ---------------------------------------------------------------- lookup

    /**
     * kind = "ac" or "size" for the Pest/Gardening and AC screens (base = price from that list),
     * otherwise "" and the config is found by the service name.
     */
    public static Config build(String name, String kind, int base) {
        String n = name.toLowerCase(Locale.ROOT);

        if ("ac".equals(kind)) return acUnits(name, base > 0 ? base : 1000);
        if ("size".equals(kind)) return propertySize(name, base > 0 ? base : 1200);

        if (n.equals("home cleaning")) return homeCleaning(name);
        if (n.contains("furniture") || n.contains("curtain, carpet")) return furniture(name);
        if (n.contains("deep cleaning")) return deepCleaning(name);
        if (n.contains("shoe")) return shoe(name);

        if (n.contains("doctor")) return doctor(name);
        if (n.contains("lab test")) return labTest(name);
        if (n.contains("nursing")) return nursing(name);
        if (n.contains("physio")) return physio(name);
        if (n.contains("immunity")) return immunity(name);

        if (n.contains("handyman") || n.contains("electrician") || n.contains("plumber")
                || n.contains("ac servicing") || n.contains("painting") || n.contains("carpenter")
                || n.contains("washing machine") || n.contains("cctv") || n.contains("ips")
                || n.contains("water pump") || n.contains("tiles") || n.contains("glass")
                || n.contains("wi-fi")) {
            return visit(name);
        }

        if (n.contains("laundry") || n.contains("wash") || n.contains("iron") || n.contains("clothes")) {
            return clothes(name);
        }
        if (n.contains("dry cleaning")) return dryClean(name);

        return packages(name);
    }

    // ---------------------------------------------------------------- cleaning

    private static Config homeCleaning(String name) {
        Config c = new Config(name, 0);
        c.rating = "4.8/5";
        c.bookings = "778k bookings";
        return c
                .with(chips("Cleaners", "How many cleaners do you need?",
                        times("1", 1), times("2", 2)))
                .with(chips("Hours", "How many hours should they stay?",
                        plus("2", 280), plus("3", 420), plus("4", 560).badge("Popular"),
                        plus("5", 700), plus("6", 840)))
                .with(cards("Frequency", "How often do you need cleaning?",
                        plus("One time", 0).bullets("Book a one time cleaning session"),
                        plus("Weekly", 0).discount(10).badge("Popular")
                                .bullets("Get the same cleaner each time", "Re-schedule easily through the app"),
                        plus("Multiple times a week", 0).discount(15)
                                .bullets("Get the same cleaner each time", "Re-schedule easily through the app")));
    }

    private static Config furniture(String name) {
        return new Config(name, 0)
                .with(chips("Item", "What needs cleaning?",
                        plus("Sofa set", 800), plus("Carpet", 600).badge("Popular"),
                        plus("Mattress", 700), plus("Curtains", 500)))
                .with(chips("Quantity", "How many?",
                        times("1", 1), times("2", 2), times("3", 3), times("4", 4)));
    }

    private static Config deepCleaning(String name) {
        return new Config(name, 0)
                .with(chips("Home size", "How big is your home?",
                        plus("1 Bed", 2500), plus("2 Bed", 3500).badge("Popular"),
                        plus("3 Bed", 4500), plus("4 Bed", 5500))
                        .hint("Bedrooms in your flat or house"))
                .with(cards("Frequency", "How often do you need deep cleaning?",
                        plus("One time", 0).bullets("Single intensive cleaning session"),
                        plus("Every 3 months", 0).discount(10)
                                .bullets("Regular deep cleaning, scheduled for you")));
    }

    private static Config shoe(String name) {
        return new Config(name, 0)
                .with(chips("Pairs", "How many pairs?",
                        plus("1", 350), plus("2", 650).badge("Popular"), plus("3", 900), plus("4", 1150)))
                .with(chips("Type", "What type of shoes?",
                        plus("Sneakers / Regular", 0), plus("Leather / Suede", 150)));
    }

    private static Config clothes(String name) {
        return new Config(name, 0)
                .with(chips("Weight", "How much laundry?",
                        plus("5 kg", 450), plus("10 kg", 800).badge("Popular"),
                        plus("15 kg", 1100), plus("20 kg", 1400)))
                .with(cards("Delivery", "How fast do you need it?",
                        plus("Standard (3 days)", 0).bullets("Pickup and delivery included"),
                        plus("Express (24 hours)", 200).bullets("Priority wash, returned within 24 hours")));
    }

    private static Config dryClean(String name) {
        return new Config(name, 0)
                .with(chips("Item", "What do you want cleaned?",
                        plus("Suit", 700), plus("Panjabi", 350).badge("Popular"),
                        plus("Saree", 500), plus("Blazer", 450)))
                .with(chips("Quantity", "How many pieces?",
                        times("1", 1), times("2", 2), times("3", 3), times("4", 4)));
    }

    // ---------------------------------------------------------------- health

    private static Config doctor(String name) {
        return new Config(name, 0)
                .with(chips("Doctor", "Which doctor do you need?",
                        plus("General", 1000), plus("Child specialist", 1200),
                        plus("Medicine specialist", 1500), plus("Gynecologist", 1500)))
                .with(cards("Visit", "When do you need the visit?",
                        plus("Regular visit", 0).bullets("Doctor visits at your chosen time"),
                        plus("Urgent (within 2 hours)", 500).badge("Fast")
                                .bullets("Next available doctor comes to you")));
    }

    private static Config labTest(String name) {
        return new Config(name, 0)
                .with(cards("Package", "Choose a test package",
                        plus("Basic health check", 1500).bullets("CBC, blood sugar, urine routine"),
                        plus("Diabetes check", 1200).bullets("HbA1c, fasting and post-meal sugar"),
                        plus("Fever panel", 1800).bullets("CBC, dengue NS1, typhoid"),
                        plus("Full body check", 4500).badge("Popular")
                                .bullets("Liver, kidney, lipid, thyroid and more")));
    }

    private static Config nursing(String name) {
        return new Config(name, 0)
                .with(chips("Shift", "How long is each shift?",
                        plus("8 hrs", 1500), plus("12 hrs", 2200).badge("Popular"), plus("24 hrs", 3800)))
                .with(chips("Days", "How many days?",
                        times("1", 1), times("3", 3), times("7", 7).discount(5), times("15", 15).discount(10)));
    }

    private static Config physio(String name) {
        return new Config(name, 1000)
                .with(chips("Area", "What needs treatment?",
                        plus("Back / Neck", 0), plus("Knee / Joint", 0), plus("Post-surgery", 300)))
                .with(chips("Sessions", "How many sessions?",
                        times("1", 1), times("3", 3).discount(5),
                        times("5", 5).discount(10).badge("Popular"), times("10", 10).discount(15)));
    }

    private static Config immunity(String name) {
        return new Config(name, 0)
                .with(cards("Package", "Choose a package",
                        plus("1 session", 1200).bullets("Single vitamin drip at home"),
                        plus("3 sessions", 2999).badge("Popular").bullets("Best for a monthly boost"),
                        plus("5 sessions", 4500).bullets("Full immunity course")));
    }

    // ---------------------------------------------------------------- handyman and others

    private static Config visit(String name) {
        return new Config(name, 0)
                .with(cards("Visit", "What do you need?",
                        plus("Inspection visit", 300)
                                .bullets("Worker checks the problem and gives a quote", "Parts and materials cost extra"),
                        plus("Half-day work", 900).badge("Popular").bullets("Up to 4 hours of work"),
                        plus("Full-day work", 1600).bullets("Up to 8 hours of work")))
                .with(chips("Workers", "How many workers?",
                        times("1", 1), times("2", 2), times("3", 3)));
    }

    private static Config packages(String name) {
        return new Config(name, 0)
                .with(cards("Package", "Choose a package",
                        plus("Basic", 800).bullets("Essential service at your home"),
                        plus("Standard", 1500).badge("Popular").bullets("Most booked, more time and care"),
                        plus("Premium", 2500).bullets("Full service by our best professionals")));
    }

    private static Config acUnits(String name, int base) {
        return new Config(name, base)
                .with(chips("AC units", "How many AC units?",
                        times("1", 1), times("2", 2).badge("Popular"),
                        times("3", 3).discount(5), times("4", 4).discount(8))
                        .hint("Discount applies automatically for 3 or more units"));
    }

    private static Config propertySize(String name, int base) {
        return new Config(name, base)
                .with(chips("Size", "What is your property size?",
                        times("Small", 1), times("Medium", 1.5).badge("Popular"), times("Large", 2))
                        .hint("Small: up to 800 sq ft  •  Medium: 800–1,500  •  Large: 1,500+"))
                .with(cards("Plan", "How often do you need this service?",
                        plus("One time", 0).bullets("Book a single visit"),
                        plus("3 visits", 0).discount(10)
                                .bullets("Follow-up visits scheduled for you"),
                        plus("6 visits", 0).discount(15).badge("Best value")
                                .bullets("Follow-up visits scheduled for you")));
    }
}