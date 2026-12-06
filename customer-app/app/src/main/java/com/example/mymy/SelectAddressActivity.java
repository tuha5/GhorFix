package com.example.mymy;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

public class SelectAddressActivity extends AppCompatActivity {

    public static final String EXTRA_ADDRESS = "SELECTED_ADDRESS";
    public static final String EXTRA_SHORT = "SELECTED_SHORT";
    private static final String PREFS = "location_prefs";

    // ---- helpers other screens can use ----
    public static String getCurrent(Context c) { return prefs(c).getString("full", ""); }
    public static String getCurrentShort(Context c) { return prefs(c).getString("short", ""); }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** "House 12, Road 3, GEC Circle, Chattogram"  ->  "GEC Circle, Chattogram" */
    private static String shortOf(String full) {
        String[] p = full.split(",\\s*");
        if (p.length >= 2) return p[p.length - 2] + ", " + p[p.length - 1];
        return full;
    }

    private static void saveCurrent(Context c, String full) {
        prefs(c).edit().putString("full", full).putString("short", shortOf(full)).apply();
    }

    private interface Picked { void on(String value); }

    // ---- state ----
    private String city = null, area = null, label = "Home";
    private TextView tvCity, tvArea, chipHome, chipOffice, chipOther, tvSavedTitle;
    private EditText etHouse, etLandmark;
    private CheckBox cbSave;
    private LinearLayout savedContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_select_address);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        tvCity = findViewById(R.id.tvCity);
        tvArea = findViewById(R.id.tvArea);
        etHouse = findViewById(R.id.etHouse);
        etLandmark = findViewById(R.id.etLandmark);
        cbSave = findViewById(R.id.cbSave);
        chipHome = findViewById(R.id.chipHome);
        chipOffice = findViewById(R.id.chipOffice);
        chipOther = findViewById(R.id.chipOther);
        tvSavedTitle = findViewById(R.id.tvSavedTitle);
        savedContainer = findViewById(R.id.savedContainer);

        tvCity.setOnClickListener(v -> pick("Select city", BdLocations.cities(), false, value -> {
            if (!value.equals(city)) {          // new city: the old area no longer applies
                area = null;
                tvArea.setText("");
            }
            city = value;
            tvCity.setText(value);
        }));

        tvArea.setOnClickListener(v -> {
            if (city == null) {
                Toast.makeText(this, "Select your city first", Toast.LENGTH_SHORT).show();
                return;
            }
            pick("Select area in " + city, BdLocations.areas(city), true, value -> {
                area = value;
                tvArea.setText(value);
            });
        });

        chipHome.setOnClickListener(v -> { label = "Home"; paintChips(); });
        chipOffice.setOnClickListener(v -> { label = "Office"; paintChips(); });
        chipOther.setOnClickListener(v -> { label = "Other"; paintChips(); });
        paintChips();

        findViewById(R.id.btnConfirm).setOnClickListener(v -> confirm());
        renderSaved();
    }

    // ---------------------------------------------------------------- saved list

    private void renderSaved() {
        savedContainer.removeAllViews();
        List<AddressStore.Item> items = AddressStore.list(this);
        tvSavedTitle.setVisibility(items.isEmpty() ? View.GONE : View.VISIBLE);

        for (int i = 0; i < items.size(); i++) {
            final int index = i;
            final AddressStore.Item it = items.get(i);
            View row = LayoutInflater.from(this).inflate(R.layout.item_saved_address, savedContainer, false);
            ((TextView) row.findViewById(R.id.tvLabel)).setText(it.label);
            ((TextView) row.findViewById(R.id.tvAddress)).setText(it.address);
            row.setOnClickListener(v -> finishWith(it.address));
            row.findViewById(R.id.btnDelete).setOnClickListener(v ->
                    new AlertDialog.Builder(this)
                            .setMessage("Delete \"" + it.label + "\"?")
                            .setNegativeButton("Cancel", null)
                            .setPositiveButton("Delete", (d, w) -> {
                                AddressStore.remove(this, index);
                                renderSaved();
                            }).show());
            savedContainer.addView(row);
        }
    }

    // ---------------------------------------------------------------- form

    private void paintChips() {
        TextView[] chips = {chipHome, chipOffice, chipOther};
        String[] names = {"Home", "Office", "Other"};
        for (int i = 0; i < chips.length; i++) {
            boolean on = names[i].equals(label);
            chips[i].setActivated(on);
            chips[i].setTextColor(on ? 0xFFFFFFFF : 0xFF334155);
        }
    }

    private void confirm() {
        String house = etHouse.getText().toString().trim();
        String landmark = etLandmark.getText().toString().trim();

        if (city == null) { toast("Select your city"); return; }
        if (area == null || area.isEmpty()) { toast("Select your area"); return; }
        if (house.length() < 3) { etHouse.setError("Enter house / flat and road"); return; }

        StringBuilder sb = new StringBuilder(house);
        if (!landmark.isEmpty()) sb.append(" (Near ").append(landmark).append(")");
        sb.append(", ").append(area).append(", ").append(city);
        String full = sb.toString();

        if (cbSave.isChecked() && !alreadySaved(full)) {
            AddressStore.add(this, label, full);
        }
        finishWith(full);
    }

    private boolean alreadySaved(String full) {
        for (AddressStore.Item it : AddressStore.list(this)) {
            if (it.address.equalsIgnoreCase(full)) return true;
        }
        return false;
    }

    private void finishWith(String full) {
        saveCurrent(this, full);
        Intent data = new Intent();
        data.putExtra(EXTRA_ADDRESS, full);
        data.putExtra(EXTRA_SHORT, shortOf(full));
        setResult(RESULT_OK, data);
        finish();
    }

    private void toast(String m) { Toast.makeText(this, m, Toast.LENGTH_SHORT).show(); }

    // ---------------------------------------------------------------- pickers

    private void pick(String title, List<String> items, boolean allowCustom, Picked cb) {
        View v = LayoutInflater.from(this).inflate(R.layout.dialog_pick_list, null);
        ((TextView) v.findViewById(R.id.tvPickTitle)).setText(title);

        EditText search = v.findViewById(R.id.etSearch);
        ListView list = v.findViewById(R.id.lvItems);
        TextView custom = v.findViewById(R.id.btnCustom);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_list_item_1, new ArrayList<>(items));
        list.setAdapter(adapter);

        AlertDialog dialog = new AlertDialog.Builder(this).setView(v).create();

        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                adapter.getFilter().filter(s);
            }
            @Override public void afterTextChanged(Editable s) { }
        });

        list.setOnItemClickListener((p, view, pos, id) -> {
            cb.on(adapter.getItem(pos));
            dialog.dismiss();
        });

        custom.setVisibility(allowCustom ? View.VISIBLE : View.GONE);
        custom.setOnClickListener(x -> {
            dialog.dismiss();
            askCustomArea(cb);
        });

        dialog.show();
    }

    private void askCustomArea(Picked cb) {
        EditText et = new EditText(this);
        et.setHint("Type your area or neighbourhood");
        et.setSingleLine(true);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        et.setPadding(pad, pad, pad, pad);

        new AlertDialog.Builder(this)
                .setTitle("Area not listed")
                .setView(et)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("OK", (d, w) -> {
                    String text = et.getText().toString().trim();
                    if (text.length() >= 3) cb.on(text);
                    else toast("Enter at least 3 letters");
                }).show();
    }
}