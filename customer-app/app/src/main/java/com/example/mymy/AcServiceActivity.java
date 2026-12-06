package com.example.mymy;

import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import android.view.View;

public class AcServiceActivity extends AppCompatActivity {

    private final Map<String, List<PestService>> data = new LinkedHashMap<>();
    private final List<TextView> chips = new ArrayList<>();
    private PestServiceAdapter adapter;
    private TextView tvBanner, tvContinue;
    private int itemCount = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ac_service);
        getWindow().setStatusBarColor(Color.parseColor("#312E81"));

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        ImageHelper.load((ImageView) findViewById(R.id.ivHero),
                ImageView.ScaleType.CENTER_CROP, "hero_", "ac_cleaning", "default");

        tvBanner = findViewById(R.id.tvBanner);
        tvContinue = findViewById(R.id.tvContinue);

        RecyclerView rv = findViewById(R.id.rvServices);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setNestedScrollingEnabled(false);
        adapter = new PestServiceAdapter(service ->
                ServiceBookingActivity.open(this, service.title, "ac",
                        ServiceCatalog.parsePrice(service.price)));
        adapter.setFallback("ac_cleaning");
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
        // ---------- AC Cleaning ----------
        add("AC Cleaning", "Basic AC Cleaning (Filter + Vent)",
                "Cleaning of filters, vents and water tray with a general check.", "800", 5);
        add("AC Cleaning", "Deep AC Cleaning (Filter + Duct)",
                "Deep wash of indoor unit and ducts to remove dust, mold and bacteria.", "1,500", 5);
        add("AC Cleaning", "Full AC Cleaning (Indoor + Outdoor)",
                "Complete cleaning of indoor unit, coil and outdoor condenser.", "2,200", 4);
        add("AC Cleaning", "Window AC Cleaning",
                "Full cleaning service for window type air conditioners.", "700", 3);

        // ---------- AC Maintenance ----------
        add("AC Maintenance", "AC General Servicing",
                "Complete checkup, cleaning and performance test of your AC.", "1,000", 4);
        add("AC Maintenance", "Annual Maintenance Contract (AMC)",
                "Regular scheduled servicing visits through the year.", "5,000", 3);
        add("AC Maintenance", "AC Installation / Uninstallation",
                "Safe fitting or removal of split and window AC, pipes extra.", "2,500", 3);
        add("AC Maintenance", "AC Shifting (Uninstall + Install)",
                "Move your AC to a new room or home with full re-installation.", "4,500", 3);

        // ---------- AC Repair ----------
        add("AC Repair", "Gas Refill (R22 / R410 / R32)",
                "Gas leak check and refill to restore cooling.", "2,500", 4);
        add("AC Repair", "Not Cooling / Water Leakage",
                "Diagnosis and repair for weak cooling or dripping water.", "1,200", 4);
        add("AC Repair", "PCB / Compressor Repair",
                "Repair or replacement of the control board or compressor.", "3,500", 3);
        add("AC Repair", "Capacitor & Fan Motor Replacement",
                "Replace faulty capacitor, indoor or outdoor fan motor.", "1,800", 3);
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
        }
    }
}