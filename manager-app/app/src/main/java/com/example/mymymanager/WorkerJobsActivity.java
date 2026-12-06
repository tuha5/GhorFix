package com.example.mymymanager;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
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

/** The worker's own jobs: start a job, finish it. Finishing notifies the manager. */
public class WorkerJobsActivity extends BaseActivity {

    private static class Job {
        int id, price;
        long ts, startedTs, finishedTs;
        String code, service, details, address, status, payMethod, payStatus, customer, phone;
    }

    private final List<Job> items = new ArrayList<>();
    private final SimpleDateFormat when = new SimpleDateFormat("EEE, d MMM  ·  h:mm a", Locale.ENGLISH);
    private Adapter adapter;
    private MaterialButtonToggleGroup toggleTab;
    private View empty;
    private TextView tvEmpty;
    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!Session.isLoggedIn(this)) {
            Intent i = new Intent(this, LoginActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
            finish();
            return;
        }
        when.setTimeZone(TimeZone.getTimeZone("Asia/Dhaka"));

        setContentView(R.layout.activity_worker_jobs);
        RecyclerView list = findViewById(R.id.list);
        Ui.edgeToEdge(findViewById(R.id.root), findViewById(R.id.header), list);

        toggleTab = findViewById(R.id.toggleTab);
        empty = findViewById(R.id.empty);
        tvEmpty = findViewById(R.id.tvEmpty);
        progress = findViewById(R.id.progress);

        adapter = new Adapter();
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        toggleTab.check(R.id.btnTabActive);
        toggleTab.addOnButtonCheckedListener((g, id, checked) -> { if (checked) load(); });
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        load();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adapter != null) load();     // a new job may have arrived while the app was in the background
    }

    private String currentTab() {
        return toggleTab.getCheckedButtonId() == R.id.btnTabDone ? "done" : "active";
    }

    private void load() {
        final String tab = currentTab();
        progress.setVisibility(View.VISIBLE);
        empty.setVisibility(View.GONE);
        ApiClient.post(this, "worker_jobs.php", ApiClient.body("tab", tab), new ApiClient.Callback() {
            @Override public void onSuccess(JSONObject response) {
                if (isFinishing() || !tab.equals(currentTab())) return;
                progress.setVisibility(View.GONE);
                items.clear();
                JSONArray arr = response.optJSONArray("items");
                if (arr != null) {
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject o = arr.optJSONObject(i);
                        if (o == null) continue;
                        Job j = new Job();
                        j.id = o.optInt("id");
                        j.code = o.optString("code");
                        j.service = o.optString("service");
                        j.details = o.optString("details");
                        j.address = o.optString("address");
                        j.status = o.optString("status");
                        j.price = o.optInt("price");
                        j.payMethod = o.optString("payment_method");
                        j.payStatus = o.optString("payment_status");
                        j.ts = o.optLong("scheduled_ts");
                        j.startedTs = o.optLong("started_ts");
                        j.finishedTs = o.optLong("finished_ts");
                        j.customer = o.optString("customer_name");
                        j.phone = o.optString("customer_phone");
                        items.add(j);
                    }
                }
                adapter.notifyDataSetChanged();
                tvEmpty.setText("active".equals(tab) ? "No jobs assigned to you yet" : "No finished jobs yet");
                empty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override public void onError(String message, int statusCode) {
                if (isFinishing()) return;
                progress.setVisibility(View.GONE);
                if (statusCode != 401) Ui.toast(WorkerJobsActivity.this, message);
            }
        });
    }

    private void act(Job j, String action) {
        progress.setVisibility(View.VISIBLE);
        ApiClient.post(this, "worker_job_action.php", ApiClient.body("booking_id", j.id, "action", action),
                new ApiClient.Callback() {
                    @Override public void onSuccess(JSONObject response) {
                        if (isFinishing()) return;
                        Ui.toast(WorkerJobsActivity.this, response.optString("message", "Saved"));
                        load();
                    }

                    @Override public void onError(String message, int statusCode) {
                        if (isFinishing()) return;
                        progress.setVisibility(View.GONE);
                        if (statusCode != 401) Ui.toast(WorkerJobsActivity.this, message);
                    }
                });
    }

    private void confirmFinish(Job j) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Finish " + j.code + "?")
                .setMessage("Your manager will be notified to confirm the job.")
                .setPositiveButton("Finish", (d, w) -> act(j, "finish"))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void open(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Ui.toast(this, "No app found to open this");
        }
    }

    private static void chip(TextView tv, String text, String bg, String fg) {
        tv.setText(text);
        tv.setTextColor(Color.parseColor(fg));
        tv.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor(bg)));
    }

    private class Adapter extends RecyclerView.Adapter<Adapter.VH> {

        class VH extends RecyclerView.ViewHolder {
            final TextView code, status, service, whenTv, details, address, customer, collect;
            final MaterialButton call, map, main;

            VH(View v) {
                super(v);
                code = v.findViewById(R.id.jCode);
                status = v.findViewById(R.id.jStatus);
                service = v.findViewById(R.id.jService);
                whenTv = v.findViewById(R.id.jWhen);
                details = v.findViewById(R.id.jDetails);
                address = v.findViewById(R.id.jAddress);
                customer = v.findViewById(R.id.jCustomer);
                collect = v.findViewById(R.id.jCollect);
                call = v.findViewById(R.id.jCall);
                map = v.findViewById(R.id.jMap);
                main = v.findViewById(R.id.jMain);
            }
        }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_job, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            Job j = items.get(position);
            boolean upcoming = "upcoming".equals(j.status);

            h.code.setText(j.code);
            h.service.setText(j.service);
            h.whenTv.setText(when.format(new Date(j.ts * 1000L)));
            h.address.setText(j.address);
            h.customer.setText(j.phone.isEmpty() ? j.customer : j.customer + "  ·  " + j.phone);

            h.details.setText(j.details);
            h.details.setVisibility(j.details.isEmpty() ? View.GONE : View.VISIBLE);

            boolean cashDue = upcoming && "Cash".equalsIgnoreCase(j.payMethod) && !"paid".equals(j.payStatus);
            h.collect.setText("Collect ৳" + j.price + " in cash");
            h.collect.setVisibility(cashDue ? View.VISIBLE : View.GONE);

            if ("completed".equals(j.status)) chip(h.status, "Completed", "#DCFCE7", "#166534");
            else if ("cancelled".equals(j.status)) chip(h.status, "Cancelled", "#FEE2E2", "#B91C1C");
            else if (j.finishedTs > 0) chip(h.status, "Waiting for manager", "#FEF3C7", "#92400E");
            else if (j.startedTs > 0) chip(h.status, "In progress", "#EEF2FF", "#4F46E5");
            else chip(h.status, "Assigned", "#E0F2FE", "#0369A1");

            // Call / Map only matter for jobs that are still open
            h.call.setVisibility(upcoming && !j.phone.isEmpty() ? View.VISIBLE : View.GONE);
            h.map.setVisibility(upcoming ? View.VISIBLE : View.GONE);
            h.call.setOnClickListener(v -> open(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + j.phone))));
            h.map.setOnClickListener(v -> open(new Intent(Intent.ACTION_VIEW,
                    Uri.parse("geo:0,0?q=" + Uri.encode(j.address)))));

            if (upcoming && j.finishedTs == 0) {
                h.main.setVisibility(View.VISIBLE);
                if (j.startedTs == 0) {
                    h.main.setText("Start job");
                    h.main.setOnClickListener(v -> act(j, "start"));
                } else {
                    h.main.setText("Finish job");
                    h.main.setOnClickListener(v -> confirmFinish(j));
                }
            } else {
                h.main.setVisibility(View.GONE);
            }
        }

        @Override
        public int getItemCount() { return items.size(); }
    }
}
