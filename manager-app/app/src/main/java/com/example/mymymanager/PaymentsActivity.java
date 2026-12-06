package com.example.mymymanager;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputFilter;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/** Owner only: verify or reject bKash / Nagad payments (replaces the old web page). */
public class PaymentsActivity extends BaseActivity {

    private static class Pay {
        int id, amount;
        long ts;
        String code, service, customer, phone, method, txn, sender, status, reason;
    }

    private final List<Pay> items = new ArrayList<>();
    private final SimpleDateFormat when = new SimpleDateFormat("d MMM, h:mm a", Locale.ENGLISH);
    private Adapter adapter;
    private MaterialButtonToggleGroup toggleTab;
    private View empty;
    private TextView tvEmpty;
    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!Session.isLoggedIn(this) || !Session.ROLE_OWNER.equals(Session.role(this))) {
            finish();       // payments are for the owner only
            return;
        }
        when.setTimeZone(TimeZone.getTimeZone("Asia/Dhaka"));

        setContentView(R.layout.activity_payments);
        RecyclerView list = findViewById(R.id.list);
        Ui.edgeToEdge(findViewById(R.id.root), findViewById(R.id.header), list);

        toggleTab = findViewById(R.id.toggleTab);
        empty = findViewById(R.id.empty);
        tvEmpty = findViewById(R.id.tvEmpty);
        progress = findViewById(R.id.progress);

        adapter = new Adapter();
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        toggleTab.check(R.id.btnTab1);
        toggleTab.addOnButtonCheckedListener((g, id, checked) -> { if (checked) load(); });
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        load();
    }

    private String currentTab() {
        int id = toggleTab.getCheckedButtonId();
        if (id == R.id.btnTab2) return "waiting";
        if (id == R.id.btnTab3) return "recent";
        return "pending";
    }

    private void load() {
        final String tab = currentTab();
        progress.setVisibility(View.VISIBLE);
        empty.setVisibility(View.GONE);
        ApiClient.post(this, "staff_payments.php", ApiClient.body("tab", tab), new ApiClient.Callback() {
            @Override public void onSuccess(JSONObject response) {
                if (isFinishing() || !tab.equals(currentTab())) return;
                progress.setVisibility(View.GONE);
                items.clear();
                JSONArray arr = response.optJSONArray("items");
                if (arr != null) {
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject o = arr.optJSONObject(i);
                        if (o == null) continue;
                        Pay p = new Pay();
                        p.id = o.optInt("id");
                        p.code = o.optString("code");
                        p.service = o.optString("service");
                        p.customer = o.optString("customer");
                        p.phone = o.optString("phone");
                        p.method = o.optString("method");
                        p.amount = o.optInt("amount");
                        p.txn = o.optString("txn_id");
                        p.sender = o.optString("sender_phone");
                        p.ts = o.optLong("ts");
                        p.status = o.optString("status");
                        p.reason = o.optString("reason");
                        items.add(p);
                    }
                }
                adapter.notifyDataSetChanged();
                tvEmpty.setText("pending".equals(tab) ? "Nothing to verify"
                        : "waiting".equals(tab) ? "No one is waiting to pay" : "No decisions yet");
                empty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override public void onError(String message, int statusCode) {
                if (isFinishing()) return;
                progress.setVisibility(View.GONE);
                if (statusCode != 401) Ui.toast(PaymentsActivity.this, message);
            }
        });
    }

    private void decide(Pay p, String action, String reason) {
        progress.setVisibility(View.VISIBLE);
        JSONObject body = ApiClient.body("payment_id", p.id, "action", action);
        if (reason != null) {
            try { body.put("reason", reason); } catch (Exception ignored) { }
        }
        ApiClient.post(this, "staff_payment_decide.php", body, new ApiClient.Callback() {
            @Override public void onSuccess(JSONObject response) {
                if (isFinishing()) return;
                Ui.toast(PaymentsActivity.this, response.optString("message", "Saved"));
                load();
            }

            @Override public void onError(String message, int statusCode) {
                if (isFinishing()) return;
                progress.setVisibility(View.GONE);
                if (statusCode != 401) Ui.toast(PaymentsActivity.this, message);
                if (statusCode == 409) load();      // someone already handled it: refresh the list
            }
        });
    }

    private void confirmVerify(Pay p) {
        String app = "nagad".equals(p.method) ? "Nagad" : "bKash";
        new MaterialAlertDialogBuilder(this)
                .setTitle("Verify " + p.code + "?")
                .setMessage("Open your " + app + " app and check that transaction " + p.txn + " is ৳" + p.amount
                        + " and was sent from " + p.sender + ".")
                .setPositiveButton("Verify", (d, w) -> decide(p, "verify", null))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void askReject(Pay p) {
        EditText et = new EditText(this);
        et.setHint("Reason shown to the customer (optional)");
        et.setFilters(new InputFilter[]{new InputFilter.LengthFilter(120)});
        FrameLayout box = new FrameLayout(this);
        int pad = Ui.dp(this, 20);
        box.setPadding(pad, Ui.dp(this, 8), pad, 0);
        box.addView(et);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Reject " + p.code + "?")
                .setView(box)
                .setPositiveButton("Reject", (d, w) -> decide(p, "reject", et.getText().toString().trim()))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private static void chip(TextView tv, String text, String bg, String fg) {
        tv.setText(text);
        tv.setTextColor(Color.parseColor(fg));
        tv.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor(bg)));
    }

    private class Adapter extends RecyclerView.Adapter<Adapter.VH> {

        class VH extends RecyclerView.ViewHolder {
            final TextView code, method, amount, service, status, txn, sender, customer, reason;
            final View actions;
            final MaterialButton verify, reject;

            VH(View v) {
                super(v);
                code = v.findViewById(R.id.pCode);
                method = v.findViewById(R.id.pMethod);
                amount = v.findViewById(R.id.pAmount);
                service = v.findViewById(R.id.pService);
                status = v.findViewById(R.id.pStatus);
                txn = v.findViewById(R.id.pTxn);
                sender = v.findViewById(R.id.pSender);
                customer = v.findViewById(R.id.pCustomer);
                reason = v.findViewById(R.id.pReason);
                actions = v.findViewById(R.id.pActions);
                verify = v.findViewById(R.id.pVerify);
                reject = v.findViewById(R.id.pReject);
            }
        }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_payment, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            Pay p = items.get(position);

            h.code.setText(p.code);
            if ("nagad".equals(p.method)) chip(h.method, "Nagad", "#FFEDD5", "#C2410C");
            else chip(h.method, "bKash", "#FCE7F3", "#BE185D");

            h.amount.setText("৳" + p.amount);
            h.service.setText(p.service);
            h.customer.setText(p.customer + "  ·  " + p.phone + "  ·  " + when.format(new Date(p.ts * 1000L)));

            boolean hasTxn = !p.txn.isEmpty();
            h.txn.setVisibility(hasTxn ? View.VISIBLE : View.GONE);
            h.txn.setText("TrxID  " + p.txn);
            h.sender.setVisibility(hasTxn ? View.VISIBLE : View.GONE);
            h.sender.setText("Paid from  " + p.sender);

            if ("pending".equals(p.status)) chip(h.status, "To verify", "#FEF3C7", "#92400E");
            else if ("verified".equals(p.status)) chip(h.status, "Verified", "#DCFCE7", "#166534");
            else if ("rejected".equals(p.status)) chip(h.status, "Rejected", "#FEE2E2", "#B91C1C");
            else chip(h.status, "No TrxID yet", "#E2E8F0", "#475569");

            boolean rejected = "rejected".equals(p.status) && !p.reason.isEmpty();
            h.reason.setVisibility(rejected ? View.VISIBLE : View.GONE);
            h.reason.setText(p.reason);

            boolean pending = "pending".equals(p.status);
            h.actions.setVisibility(pending ? View.VISIBLE : View.GONE);
            h.verify.setOnClickListener(v -> confirmVerify(p));
            h.reject.setOnClickListener(v -> askReject(p));
        }

        @Override
        public int getItemCount() { return items.size(); }
    }
}
