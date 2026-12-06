package com.example.mymy;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class WalletActivity extends AppCompatActivity {

    private final List<WalletEntry> all = new ArrayList<>();
    private final NumberFormat money = NumberFormat.getInstance(Locale.US);
    private WalletAdapter adapter;
    private TextView tabActive, tabUsed, tvEmpty, tvBalance;
    private boolean showingEarned = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_wallet);
        getWindow().setStatusBarColor(Color.parseColor("#312E81"));

        ImageView btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());

        tvBalance = findViewById(R.id.tvBalance);
        tabActive = findViewById(R.id.tabActive);
        tabUsed = findViewById(R.id.tabUsed);
        tvEmpty = findViewById(R.id.tvEmpty);

        tabActive.setText("Earned");
        tabUsed.setText("Spent");
        findViewById(R.id.btnGiftCard).setVisibility(View.GONE);   // no gift-card feature on the server

        RecyclerView rv = findViewById(R.id.rvVouchers);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new WalletAdapter();
        rv.setAdapter(adapter);

        tabActive.setOnClickListener(v -> showTab(true));
        tabUsed.setOnClickListener(v -> showTab(false));
        showTab(true);

        load();
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        ApiClient.post(this, "wallet_history.php", ApiClient.body(), new ApiClient.Callback() {
            @Override
            public void onSuccess(JSONObject r) {
                if (isFinishing()) return;
                tvBalance.setText("৳" + money.format(r.optInt("balance")));
                all.clear();
                JSONArray arr = r.optJSONArray("items");
                for (int i = 0; arr != null && i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o != null) all.add(WalletEntry.fromJson(o));
                }
                showTab(showingEarned);
            }

            @Override
            public void onError(String message, int statusCode) {
                // keep whatever was already shown
            }
        });
    }

    private void showTab(boolean earned) {
        showingEarned = earned;
        tabActive.setBackgroundResource(earned ? R.drawable.bg_tab_selected : 0);
        tabUsed.setBackgroundResource(earned ? 0 : R.drawable.bg_tab_selected);
        tabActive.setTextColor(Color.parseColor(earned ? "#FFFFFF" : "#334155"));
        tabUsed.setTextColor(Color.parseColor(earned ? "#334155" : "#FFFFFF"));

        List<WalletEntry> filtered = new ArrayList<>();
        for (WalletEntry e : all) {
            if ((e.amount >= 0) == earned) filtered.add(e);
        }
        adapter.setItems(filtered);

        tvEmpty.setText(earned ? "No wallet credit yet" : "Nothing spent from your wallet yet");
        tvEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }
}