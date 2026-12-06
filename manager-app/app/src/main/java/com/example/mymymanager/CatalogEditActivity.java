package com.example.mymymanager;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;

import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Owner-only: full section/option price editor for ONE service, loaded from CatalogActivity. */
public class CatalogEditActivity extends BaseActivity {

    private JSONObject item;
    private final List<JSONObject> sections = new ArrayList<>();
    private android.widget.LinearLayout sectionContainer;
    private TextInputEditText etName, etBase;
    private MaterialSwitch swActive;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_catalog_edit);

        if (!Session.isLoggedIn(this) || !Session.ROLE_OWNER.equals(Session.role(this))) {
            finish();
            return;
        }

        View root = findViewById(R.id.root);
        View header = findViewById(R.id.header);
        View scroll = findViewById(R.id.scroll);
        Ui.edgeToEdge(root, header, scroll);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        etName = findViewById(R.id.etName);
        etBase = findViewById(R.id.etBase);
        swActive = findViewById(R.id.swActive);
        sectionContainer = findViewById(R.id.sectionContainer);

        String json = getIntent().getStringExtra(CatalogActivity.EXTRA_ITEM_JSON);
        try {
            item = new JSONObject(json == null ? "{}" : json);
        } catch (Exception e) {
            item = new JSONObject();
        }

        boolean isNew = item.optString("name", "").isEmpty();
        etName.setText(item.optString("name", ""));
        etName.setEnabled(isNew);   // name is the key; don't allow renaming an existing service
        int base = item.optInt("base", 0);
        etBase.setText(base != 0 ? String.valueOf(base) : "");
        swActive.setChecked(item.optBoolean("active", true));

        JSONArray secArr = item.optJSONArray("sections");
        for (int i = 0; secArr != null && i < secArr.length(); i++) {
            JSONObject s = secArr.optJSONObject(i);
            if (s != null) sections.add(s);
        }
        for (JSONObject s : sections) addSectionView(s);

        findViewById(R.id.btnAddSection).setOnClickListener(v -> {
            JSONObject s = new JSONObject();
            try {
                s.put("title", "");
                s.put("cards", false);
                s.put("options", new JSONArray());
            } catch (Exception ignored) { }
            sections.add(s);
            addSectionView(s);
        });

        findViewById(R.id.btnSave).setOnClickListener(v -> save());
    }

    private void addSectionView(JSONObject sec) {
        View block = LayoutInflater.from(this).inflate(R.layout.item_catalog_section, sectionContainer, false);
        TextInputEditText etTitle = block.findViewById(R.id.etSectionTitle);
        TextInputEditText etHint = block.findViewById(R.id.etSectionHint);
        MaterialSwitch swCards = block.findViewById(R.id.swCards);
        android.widget.LinearLayout optionContainer = block.findViewById(R.id.optionContainer);

        etTitle.setText(sec.optString("title", ""));
        etHint.setText(sec.optString("hint", ""));
        swCards.setChecked(sec.optBoolean("cards", false));

        etTitle.addTextChangedListener(watch(s -> putSafe(sec, "title", s)));
        etHint.addTextChangedListener(watch(s -> putSafe(sec, "hint", s)));
        swCards.setOnCheckedChangeListener((b, checked) -> putSafe(sec, "cards", checked));

        final List<JSONObject> options = new ArrayList<>();
        JSONArray optArr = sec.optJSONArray("options");
        for (int i = 0; optArr != null && i < optArr.length(); i++) {
            JSONObject o = optArr.optJSONObject(i);
            if (o != null) options.add(o);
        }
        for (JSONObject o : options) addOptionView(optionContainer, sec, options, o);

        block.findViewById(R.id.btnAddOption).setOnClickListener(v -> {
            JSONObject o = new JSONObject();
            try {
                o.put("label", "");
                o.put("add", 0);
                o.put("mult", 1);
                o.put("discountPct", 0);
            } catch (Exception ignored) { }
            options.add(o);
            addOptionView(optionContainer, sec, options, o);
        });

        block.findViewById(R.id.btnRemoveSection).setOnClickListener(v -> {
            sections.remove(sec);
            sectionContainer.removeView(block);
        });

        sectionContainer.addView(block);
    }

    private void addOptionView(android.widget.LinearLayout container, JSONObject sec,
                                List<JSONObject> options, JSONObject opt) {
        View row = LayoutInflater.from(this).inflate(R.layout.item_catalog_option, container, false);
        TextInputEditText etLabel = row.findViewById(R.id.etLabel);
        TextInputEditText etAdd = row.findViewById(R.id.etAdd);
        TextInputEditText etMult = row.findViewById(R.id.etMult);
        TextInputEditText etDiscount = row.findViewById(R.id.etDiscount);
        TextInputEditText etBadge = row.findViewById(R.id.etBadge);

        etLabel.setText(opt.optString("label", ""));
        int add = opt.optInt("add", 0);
        etAdd.setText(add != 0 ? String.valueOf(add) : "");
        double mult = opt.optDouble("mult", 1);
        etMult.setText(mult != 1 ? String.valueOf(mult) : "1");
        int disc = opt.optInt("discountPct", 0);
        etDiscount.setText(disc != 0 ? String.valueOf(disc) : "");
        etBadge.setText(opt.optString("badge", ""));

        etLabel.addTextChangedListener(watch(s -> putSafe(opt, "label", s)));
        etAdd.addTextChangedListener(watch(s -> putNum(opt, "add", s)));
        etMult.addTextChangedListener(watch(s -> putDouble(opt, "mult", s)));
        etDiscount.addTextChangedListener(watch(s -> putNum(opt, "discountPct", s)));
        etBadge.addTextChangedListener(watch(s -> putSafe(opt, "badge", s)));

        row.findViewById(R.id.btnRemoveOption).setOnClickListener(v -> {
            options.remove(opt);
            container.removeView(row);
        });

        container.addView(row);
    }

    private void putSafe(JSONObject o, String key, String value) {
        try { o.put(key, value); } catch (Exception ignored) { }
    }
    private void putSafe(JSONObject o, String key, boolean value) {
        try { o.put(key, value); } catch (Exception ignored) { }
    }
    private void putNum(JSONObject o, String key, String value) {
        try { o.put(key, value.isEmpty() ? 0 : Integer.parseInt(value)); } catch (Exception ignored) { }
    }
    private void putDouble(JSONObject o, String key, String value) {
        try { o.put(key, value.isEmpty() ? 1.0 : Double.parseDouble(value)); } catch (Exception ignored) { }
    }

    private interface TextCallback { void on(String s); }

    private TextWatcher watch(TextCallback cb) {
        return new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) { }
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { cb.on(s.toString()); }
        };
    }

    private void save() {
        String name = etName.getText().toString().trim();
        if (name.isEmpty()) { Ui.toast(this, "Enter a service name"); return; }
        if (sections.isEmpty()) { Ui.toast(this, "Add at least one section"); return; }

        int base;
        try { base = etBase.getText().toString().trim().isEmpty() ? 0
                : Integer.parseInt(etBase.getText().toString().trim()); } catch (Exception e) { base = 0; }

        JSONArray secArr = new JSONArray();
        for (JSONObject s : sections) secArr.put(s);

        JSONObject body = ApiClient.body("name", name, "base", base, "active", swActive.isChecked() ? 1 : 0);
        try { body.put("sections", secArr); } catch (Exception ignored) { }

        ApiClient.post(this, "staff_catalog_save_one.php", body, new ApiClient.Callback() {
            @Override public void onSuccess(JSONObject r) {
                Ui.toast(CatalogEditActivity.this, "Saved");
                finish();
            }
            @Override public void onError(String message, int statusCode) {
                Ui.toast(CatalogEditActivity.this, message);
            }
        });
    }
}
