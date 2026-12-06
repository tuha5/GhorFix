package com.example.mymymanager;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

/** Owner-only screen to add, edit, and remove service prices. The server will refuse to
 *  create a booking for any service that isn't listed here with a price above zero. */
public class PricesActivity extends BaseActivity {

    private final List<JSONObject> items = new ArrayList<>();
    private Adapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_prices);

        if (!Session.isLoggedIn(this) || !Session.ROLE_OWNER.equals(Session.role(this))) {
            finish();
            return;
        }

        View root = findViewById(R.id.root);
        View header = findViewById(R.id.header);
        RecyclerView list = findViewById(R.id.list);
        Ui.edgeToEdge(root, header, list);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        adapter = new Adapter();
        list.setLayoutManager(new androidx.recyclerview.widget.LinearLayoutManager(this));
        list.setAdapter(adapter);

        findViewById(R.id.btnAdd).setOnClickListener(v -> {
            JSONObject it = new JSONObject();
            try {
                it.put("name", "");
                it.put("category", "");
                it.put("price", 0);
                it.put("active", true);
            } catch (Exception ignored) { }
            items.add(it);
            adapter.notifyItemInserted(items.size() - 1);
            list.scrollToPosition(items.size() - 1);
        });

        findViewById(R.id.btnSave).setOnClickListener(v -> save());

        load();
    }

    private void load() {
        ApiClient.post(this, "staff_prices_get.php", ApiClient.body(), new ApiClient.Callback() {
            @Override public void onSuccess(JSONObject r) {
                items.clear();
                JSONArray arr = r.optJSONArray("items");
                if (arr != null) {
                    for (int i = 0; i < arr.length(); i++) {
                        items.add(arr.optJSONObject(i));
                    }
                }
                adapter.notifyDataSetChanged();
            }
            @Override public void onError(String message, int statusCode) {
                Ui.toast(PricesActivity.this, message);
            }
        });
    }

    private void save() {
        JSONArray arr = new JSONArray();
        for (JSONObject it : items) {
            String name = it.optString("name", "").trim();
            if (name.isEmpty()) continue;
            arr.put(it);
        }
        JSONObject body = new JSONObject();
        try {
            body.put("items", arr);
        } catch (Exception ignored) { }

        ApiClient.post(this, "staff_prices_save.php", body, new ApiClient.Callback() {
            @Override public void onSuccess(JSONObject r) {
                Ui.toast(PricesActivity.this, "Saved");
                load();
            }
            @Override public void onError(String message, int statusCode) {
                Ui.toast(PricesActivity.this, message);
            }
        });
    }

    private class Adapter extends RecyclerView.Adapter<Adapter.VH> {
        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_edit_price, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            h.bind(items.get(position));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        class VH extends RecyclerView.ViewHolder {
            final TextInputEditText etName, etCategory, etPrice;
            final MaterialSwitch swActive;
            final ImageButton btnRemove;
            TextWatcher nameWatcher, categoryWatcher, priceWatcher;

            VH(@NonNull View v) {
                super(v);
                etName = v.findViewById(R.id.etName);
                etCategory = v.findViewById(R.id.etCategory);
                etPrice = v.findViewById(R.id.etPrice);
                swActive = v.findViewById(R.id.swActive);
                btnRemove = v.findViewById(R.id.btnRemove);
            }

            void bind(JSONObject it) {
                if (nameWatcher != null) etName.removeTextChangedListener(nameWatcher);
                if (categoryWatcher != null) etCategory.removeTextChangedListener(categoryWatcher);
                if (priceWatcher != null) etPrice.removeTextChangedListener(priceWatcher);

                etName.setText(it.optString("name", ""));
                etCategory.setText(it.optString("category", ""));
                int price = it.optInt("price", 0);
                etPrice.setText(price > 0 ? String.valueOf(price) : "");
                swActive.setChecked(it.optBoolean("active", true));

                nameWatcher = simpleWatcher(s -> setSafe(it, "name", s));
                categoryWatcher = simpleWatcher(s -> setSafe(it, "category", s));
                priceWatcher = simpleWatcher(s -> {
                    try { it.put("price", s.isEmpty() ? 0 : Integer.parseInt(s)); } catch (Exception ignored) { }
                });

                etName.addTextChangedListener(nameWatcher);
                etCategory.addTextChangedListener(categoryWatcher);
                etPrice.addTextChangedListener(priceWatcher);

                swActive.setOnCheckedChangeListener((btn, checked) -> setSafe(it, "active", checked));

                btnRemove.setOnClickListener(v -> {
                    int pos = getBindingAdapterPosition();
                    if (pos == RecyclerView.NO_POSITION) return;
                    items.remove(pos);
                    notifyItemRemoved(pos);
                });
            }

            private void setSafe(JSONObject it, String key, String value) {
                try { it.put(key, value); } catch (Exception ignored) { }
            }

            private void setSafe(JSONObject it, String key, boolean value) {
                try { it.put(key, value); } catch (Exception ignored) { }
            }
        }
    }

    private interface TextCallback { void on(String s); }

    private TextWatcher simpleWatcher(TextCallback cb) {
        return new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) { }
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { cb.on(s.toString()); }
        };
    }
}
