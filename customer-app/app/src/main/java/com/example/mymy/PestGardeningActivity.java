package com.example.mymy;

import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.widget.ImageView;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class PestGardeningActivity extends AppCompatActivity {

    private final Map<String, List<PestService>> data = new LinkedHashMap<>();
    private final List<TextView> chips = new ArrayList<>();
    private PestServiceAdapter adapter;
    private TextView tvBanner, tvContinue;
    private int itemCount = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pest_gardening);
        getWindow().setStatusBarColor(Color.parseColor("#312E81"));

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        ImageHelper.load((ImageView) findViewById(R.id.ivHero),
                ImageView.ScaleType.CENTER_CROP, "hero_", "pest_control", "default");

        tvBanner = findViewById(R.id.tvBanner);
        tvContinue = findViewById(R.id.tvContinue);

        RecyclerView rv = findViewById(R.id.rvServices);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setNestedScrollingEnabled(false);
        adapter = new PestServiceAdapter(service ->
                ServiceBookingActivity.open(this, service.title, "size",
                        ServiceCatalog.parsePrice(service.price)));
        adapter.setFallback("pest_control");
        rv.setAdapter(adapter);

        loadData();
        buildChips();
        selectCategory(data.keySet().iterator().next());
        updateBottomBar();

        tvContinue.setOnClickListener(v -> {
            if (itemCount > 0) {
                // TODO: go to the booking / checkout screen
                Toast.makeText(this, "Continue to booking", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void add(String category, String title, String desc, String price, int options) {
        if (!data.containsKey(category)) data.put(category, new ArrayList<>());
        data.get(category).add(new PestService(title, desc, price, options));
    }

    /** Sample services and BDT prices: change these to your real services and rates */
    private void loadData() {
        // ---------- Pest control ----------
        add("Cockroaches", "Flat / Apartment", "Keep your flat cockroach-free with our gel and spray treatment.", "1,200", 6);
        add("Cockroaches", "House / Duplex", "Full house treatment including kitchen, drains and storerooms.", "2,000", 4);
        add("Cockroaches", "Restaurant / Shop", "Commercial cockroach control for kitchens and shops.", "3,000", 3);

        add("Ants", "Flat / Apartment", "Targeted ant treatment for kitchen, balcony and window frames.", "1,000", 4);
        add("Ants", "House / Duplex", "Complete ant colony removal inside and around your home.", "1,800", 3);

        add("Termites", "Flat / Apartment", "Anti-termite treatment for wood work, doors and wardrobes.", "3,500", 4);
        add("Termites", "House / Building", "Drilling and chemical treatment to protect the building structure.", "8,000", 3);

        add("Bed Bugs", "Bed & Mattress", "Safe treatment for beds, mattresses and sofas.", "1,500", 3);
        add("Bed Bugs", "Full Flat", "Complete bed bug removal for the whole flat.", "3,000", 3);

        add("Mosquito", "Home Fogging", "Mosquito fogging and spray inside your home.", "1,200", 3);
        add("Mosquito", "Garden & Rooftop", "Outdoor mosquito control for gardens, rooftops and drains.", "1,800", 3);

        add("Rodents", "Home Rat Control", "Rat trapping, baiting and entry point sealing.", "1,800", 3);
        add("Rodents", "Godown / Shop", "Rodent control for warehouses, shops and offices.", "3,500", 3);

        // ---------- Gardening ----------
        add("Garden Care", "Monthly Garden Maintenance", "Regular watering, weeding, pruning and soil care.", "1,500", 4);
        add("Garden Care", "Plant Care & Fertilizing", "Fertilizer, soil mix and health check for your plants.", "800", 3);
        add("Garden Care", "Plant Pest Treatment", "Treatment for insects and plant diseases.", "900", 3);

        add("Rooftop Garden", "Rooftop Garden Setup", "Planning and setup of a new rooftop garden with pots and soil.", "8,000", 4);
        add("Rooftop Garden", "Rooftop Garden Maintenance", "Monthly care for your existing rooftop garden.", "2,500", 3);

        add("Lawn & Trees", "Lawn Mowing & Grass Cutting", "Grass cutting and lawn clean-up with tools provided.", "1,200", 3);
        add("Lawn & Trees", "Tree Trimming", "Safe pruning of trees, hedges and palm branches.", "2,000", 3);
    }

    private void buildChips() {
        LinearLayout container = findViewById(R.id.chipContainer);
        float d = getResources().getDisplayMetrics().density;

        for (String category : data.keySet()) {
            TextView chip = new TextView(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, (int) (36 * d));
            lp.setMarginEnd((int) (8 * d));
            chip.setLayoutParams(lp);
            chip.setText(category);
            chip.setTextSize(13);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding((int) (16 * d), 0, (int) (16 * d), 0);
            chip.setOnClickListener(v -> selectCategory(category));
            container.addView(chip);
            chips.add(chip);
        }
    }

    private void selectCategory(String category) {
        int index = 0;
        for (String key : data.keySet()) {
            boolean selected = key.equals(category);
            TextView chip = chips.get(index++);
            chip.setBackgroundResource(selected ? R.drawable.bg_chip_selected : R.drawable.bg_chip);
            chip.setTextColor(Color.parseColor(selected ? "#4F46E5" : "#0F172A"));
        }
        tvBanner.setText(category);
        adapter.setItems(data.get(category));
        adapter.setCategory(category);
    }

    private void updateBottomBar() {
        if (itemCount == 0) {
            tvContinue.setText("Add an item to continue.");
            tvContinue.setTextColor(Color.parseColor("#312E81"));
        } else {
            tvContinue.setText("Continue  (" + itemCount + (itemCount == 1 ? " item)" : " items)"));
            tvContinue.setTextColor(Color.parseColor("#4F46E5"));
            tvContinue.setVisibility(View.GONE);
        }
    }
}