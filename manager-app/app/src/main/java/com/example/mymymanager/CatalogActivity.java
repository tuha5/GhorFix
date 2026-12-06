package com.example.mymymanager;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Owner-only: the live-editable list of services and their section/option prices. Tap a row
 *  to edit its full pricing structure in CatalogEditActivity. */
public class CatalogActivity extends BaseActivity {

    public static final String EXTRA_ITEM_JSON = "item_json";
    private final List<JSONObject> items = new ArrayList<>();
    private RecyclerView list;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_catalog);

        if (!Session.isLoggedIn(this) || !Session.ROLE_OWNER.equals(Session.role(this))) {
            finish();
            return;
        }

        View root = findViewById(R.id.root);
        View header = findViewById(R.id.header);
        list = findViewById(R.id.list);
        Ui.edgeToEdge(root, header, list);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnAdd).setOnClickListener(v -> {
            JSONObject blank = new JSONObject();
            try {
                blank.put("name", "");
                blank.put("base", 0);
                blank.put("active", true);
                blank.put("sections", new JSONArray());
            } catch (Exception ignored) { }
            openEdit(blank);
        });

        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(new Adapter());
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        ApiClient.post(this, "staff_catalog_get.php", ApiClient.body(), new ApiClient.Callback() {
            @Override public void onSuccess(JSONObject r) {
                items.clear();
                JSONArray arr = r.optJSONArray("items");
                for (int i = 0; arr != null && i < arr.length(); i++) {
                    items.add(arr.optJSONObject(i));
                }
                list.getAdapter().notifyDataSetChanged();
            }
            @Override public void onError(String message, int statusCode) {
                Ui.toast(CatalogActivity.this, message);
            }
        });
    }

    private void openEdit(JSONObject item) {
        Intent i = new Intent(this, CatalogEditActivity.class);
        i.putExtra(EXTRA_ITEM_JSON, item.toString());
        startActivity(i);
    }

    private class Adapter extends RecyclerView.Adapter<Adapter.VH> {
        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_catalog_service, parent, false);
            return new VH(v);
        }

        @Override public void onBindViewHolder(@NonNull VH h, int position) {
            JSONObject it = items.get(position);
            String name = it.optString("name", "");
            int base = it.optInt("base", 0);
            int sections = it.optJSONArray("sections") == null ? 0 : it.optJSONArray("sections").length();
            boolean active = it.optBoolean("active", true);

            h.tvName.setText(name);
            String meta = sections + (sections == 1 ? " section" : " sections")
                    + (base > 0 ? "  ·  base ৳" + base : "")
                    + (active ? "" : "  ·  inactive");
            h.tvMeta.setText(meta);
            h.itemView.setOnClickListener(v -> openEdit(it));
        }

        @Override public int getItemCount() { return items.size(); }

        class VH extends RecyclerView.ViewHolder {
            final android.widget.TextView tvName, tvMeta;
            VH(@NonNull View v) {
                super(v);
                tvName = v.findViewById(R.id.tvName);
                tvMeta = v.findViewById(R.id.tvMeta);
            }
        }
    }
}
