package com.example.mymy;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Full A-Z list of every bookable service, with search. Opened from the Home screen box */
public class AllServicesActivity extends AppCompatActivity {

    private static class Item {
        final String name, category;
        final Runnable action;
        Item(String name, String category, Runnable action) {
            this.name = name;
            this.category = category;
            this.action = action;
        }
    }

    private final List<Item> all = new ArrayList<>();
    private LinearLayout listContainer;
    private TextView tvNoResults;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_all_services);

        listContainer = findViewById(R.id.listContainer);
        tvNoResults = findViewById(R.id.tvNoResults);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        buildCatalog();
        Collections.sort(all, (a, b) -> a.name.compareToIgnoreCase(b.name));
        render(all);

        EditText etSearch = findViewById(R.id.etSearch);
        ImageView btnClear = findViewById(R.id.btnClearSearch);

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) { }
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) { }
            @Override public void afterTextChanged(Editable s) {
                btnClear.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
                filter(s.toString());
            }
        });
        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                hideKeyboard(etSearch);
                return true;
            }
            return false;
        });
        btnClear.setOnClickListener(v -> etSearch.setText(""));
    }

    private String norm(String s) {
        return s.toLowerCase().replace("&", "and").trim();
    }

    private void filter(String rawQuery) {
        String query = norm(rawQuery);
        if (query.isEmpty()) {
            render(all);
            return;
        }
        List<Item> matches = new ArrayList<>();
        for (Item it : all) {
            if (norm(it.name).contains(query) || norm(it.category).contains(query)) matches.add(it);
        }
        render(matches);
    }

    private void render(List<Item> items) {
        listContainer.removeAllViews();
        for (Item item : items) {
            View row = LayoutInflater.from(this).inflate(R.layout.item_handyman_service, listContainer, false);
            ImageHelper.loadOrIcon((ImageView) row.findViewById(R.id.ivRowImage),
                    ImageView.ScaleType.CENTER_CROP, ServiceIcons.forName(item.name), 22,
                    ServiceIcons.TEAL, "img_", item.name);
            String label = item.category.isEmpty() ? item.name : item.name + "  ·  " + item.category;
            ((TextView) row.findViewById(R.id.tvServiceName)).setText(label);
            row.setOnClickListener(v -> {
                hideKeyboard(v);
                item.action.run();
            });
            listContainer.addView(row);
        }
        tvNoResults.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void hideKeyboard(View view) {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
    }

    private void book(String name) {
        ServiceBookingActivity.open(this, name);
    }

    /** The same names used throughout the app's search index and booking flow — these are the
     *  exact strings that must match the names you enter in MymyManager's Prices screen. */
    private void buildCatalog() {
        add("Home Cleaning", "", () -> book("Home Cleaning"));
        add("AC Cleaning & Repair", "", () -> startActivity(new Intent(this, AcServiceActivity.class)));
        add("Pest Control & Gardening", "", () -> startActivity(new Intent(this, PestGardeningActivity.class)));

        for (String s : new String[]{"Furniture Cleaning", "Deep Cleaning", "Shoe Cleaning",
                "Clothes Cleaning", "Premium Laundry Cleaning"}) add(s, "Cleaning", () -> book(s));

        for (String s : new String[]{"Doctor Consultation", "Lab Tests at Home", "Nursing Care",
                "Physiotherapy", "Immunity Booster"}) add(s, "Health at Home", () -> book(s));

        for (String s : new String[]{"Women Salon at Home", "Massage at Home", "Hair Salon"})
            add(s, "Salon & Spa at Home", () -> book(s));

        for (String s : new String[]{"General Handyman & Repair", "Electrician", "Plumber & Sanitary Work",
                "AC Servicing & Repair", "Home Painting", "Carpenter & Furniture Repair",
                "Fridge & Washing Machine Repair", "CCTV & Doorbell Installation",
                "IPS, Stabilizer & Generator Repair", "Water Pump & Tank Repair",
                "Tiles & Mason Work", "Glass & Aluminium Work", "Wi-Fi & Router Setup"})
            add(s, "Handyman & Maintenance", () -> book(s));

        for (String s : new String[]{"Wash & Iron", "Ironing Only",
                "Dry Cleaning (Suit, Panjabi, Saree)", "Curtain, Carpet & Blanket Cleaning"})
            add(s, "Laundry & Dry Cleaning", () -> book(s));

        add("Salon & Spa at Home", "", () -> book("Salon & Spa at Home"));
        add("Diwali Install", "", () -> book("Diwali Install"));
        add("Move-in / Move-out", "", () -> book("Move-in / Move-out"));
        add("Car Services", "", () -> book("Car Services"));
    }

    private void add(String name, String category, Runnable action) {
        // Avoid duplicates: a few names (e.g. "Salon & Spa at Home") are reachable two ways in the
        // original search index; keep only the first one added.
        for (Item it : all) if (it.name.equalsIgnoreCase(name)) return;
        all.add(new Item(name, category, action));
    }
}
