package com.example.mymymanager;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.bottomsheet.BottomSheetDialog;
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

/** Booking list for the owner and managers, with "assign a worker". */
public class BookingsActivity extends BaseActivity {

    private static class Booking {
        int id, price, workerId;
        long ts, startedTs, finishedTs;
        String code, service, address, status, payMethod, payStatus, workerName, customer, phone;
    }

    private static class Worker {
        int id, dayJobs, done;
        double rating;
        String name;
        boolean free, current;
    }

    private final List<Booking> items = new ArrayList<>();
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

        when.setTimeZone(TimeZone.getTimeZone("Asia/Dhaka"));   // jobs are in Bangladesh time

        setContentView(R.layout.activity_bookings);
        RecyclerView list = findViewById(R.id.list);
        Ui.edgeToEdge(findViewById(R.id.root), findViewById(R.id.header), list);

        toggleTab = findViewById(R.id.toggleTab);
        empty = findViewById(R.id.empty);
        tvEmpty = findViewById(R.id.tvEmpty);
        progress = findViewById(R.id.progress);

        if (Session.ROLE_MANAGER.equals(Session.role(this))) {
            ((TextView) findViewById(R.id.tvTitle)).setText("Jobs to assign");
        }

        adapter = new Adapter();
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        toggleTab.check(R.id.btnTabNeed);
        toggleTab.addOnButtonCheckedListener((g, id, checked) -> { if (checked) load(); });
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        load();
    }

    private String currentTab() {
        int id = toggleTab.getCheckedButtonId();
        if (id == R.id.btnTabAssigned) return "assigned";
        if (id == R.id.btnTabDone) return "done";
        return "need_worker";
    }

    // ------------------------------------------------------------ bookings

    private void load() {
        final String tab = currentTab();
        progress.setVisibility(View.VISIBLE);
        empty.setVisibility(View.GONE);
        ApiClient.post(this, "staff_bookings.php", ApiClient.body("tab", tab), new ApiClient.Callback() {
            @Override public void onSuccess(JSONObject response) {
                if (isFinishing() || !tab.equals(currentTab())) return;   // ignore an answer for a tab we left
                progress.setVisibility(View.GONE);
                items.clear();
                JSONArray arr = response.optJSONArray("items");
                if (arr != null) {
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject o = arr.optJSONObject(i);
                        if (o == null) continue;
                        Booking b = new Booking();
                        b.id = o.optInt("id");
                        b.code = o.optString("code");
                        b.service = o.optString("service");
                        b.address = o.optString("address");
                        b.status = o.optString("status");
                        b.price = o.optInt("price");
                        b.payMethod = o.optString("payment_method");
                        b.payStatus = o.optString("payment_status");
                        b.ts = o.optLong("scheduled_ts");
                        b.startedTs = o.optLong("started_ts");
                        b.finishedTs = o.optLong("finished_ts");
                        b.workerId = o.optInt("worker_id");
                        b.workerName = o.optString("worker_name");
                        b.customer = o.optString("customer_name");
                        b.phone = o.optString("customer_phone");
                        items.add(b);
                    }
                }
                adapter.notifyDataSetChanged();
                tvEmpty.setText("need_worker".equals(tab) ? "Every booking has a worker"
                        : "assigned".equals(tab) ? "No assigned jobs" : "No past bookings");
                empty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override public void onError(String message, int statusCode) {
                if (isFinishing()) return;
                progress.setVisibility(View.GONE);
                if (statusCode != 401) Ui.toast(BookingsActivity.this, message);
            }
        });
    }

    // ------------------------------------------------------------ assigning

    private void openWorkerSheet(Booking b) {
        progress.setVisibility(View.VISIBLE);
        ApiClient.post(this, "booking_workers.php", ApiClient.body("booking_id", b.id), new ApiClient.Callback() {
            @Override public void onSuccess(JSONObject response) {
                if (isFinishing()) return;
                progress.setVisibility(View.GONE);

                List<Worker> workers = new ArrayList<>();
                JSONArray arr = response.optJSONArray("items");
                if (arr != null) {
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject o = arr.optJSONObject(i);
                        if (o == null) continue;
                        Worker w = new Worker();
                        w.id = o.optInt("id");
                        w.name = o.optString("name");
                        w.free = o.optBoolean("free");
                        w.dayJobs = o.optInt("day_jobs");
                        w.rating = o.optDouble("rating", 0);
                        w.done = o.optInt("done");
                        w.current = o.optBoolean("current");
                        workers.add(w);
                    }
                }
                showSheet(b, response.optString("category"), workers);
            }

            @Override public void onError(String message, int statusCode) {
                if (isFinishing()) return;
                progress.setVisibility(View.GONE);
                if (statusCode != 401) Ui.toast(BookingsActivity.this, message);
            }
        });
    }

    private void showSheet(Booking b, String category, List<Worker> workers) {
        BottomSheetDialog dlg = new BottomSheetDialog(this);
        View v = getLayoutInflater().inflate(R.layout.sheet_workers, null);
        dlg.setContentView(v);

        ((TextView) v.findViewById(R.id.shSub)).setText(
                b.code + "  ·  " + b.service + "  ·  " + when.format(new Date(b.ts * 1000L)));

        View remove = v.findViewById(R.id.shRemove);
        if (b.workerId > 0) {
            remove.setVisibility(View.VISIBLE);
            remove.setOnClickListener(x -> assign(b, 0, false, dlg));
        }

        RecyclerView rv = v.findViewById(R.id.shList);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(new WorkerAdapter(workers, w -> {
            if (w.current) { dlg.dismiss(); return; }
            assign(b, w.id, false, dlg);
        }));
        v.findViewById(R.id.shEmpty).setVisibility(workers.isEmpty() ? View.VISIBLE : View.GONE);

        if (workers.size() > 4) {   // long list: keep the sheet to about half the screen and let it scroll
            DisplayMetrics dm = getResources().getDisplayMetrics();
            rv.getLayoutParams().height = (int) (dm.heightPixels * 0.5f);
        }
        dlg.show();
    }

    private void assign(Booking b, int workerId, boolean force, BottomSheetDialog dlg) {
        progress.setVisibility(View.VISIBLE);
        ApiClient.post(this, "booking_assign.php",
                ApiClient.body("booking_id", b.id, "worker_id", workerId, "force", force),
                new ApiClient.Callback() {
                    @Override public void onSuccess(JSONObject response) {
                        if (isFinishing()) return;
                        dlg.dismiss();
                        Ui.toast(BookingsActivity.this, response.optString("message", "Saved"));
                        load();
                    }

                    @Override public void onError(String message, int statusCode) {
                        if (isFinishing()) return;
                        progress.setVisibility(View.GONE);
                        if (statusCode == 409 && !force) {
                            // The worker already has a job around that time: let the person decide
                            new MaterialAlertDialogBuilder(BookingsActivity.this)
                                    .setTitle("Worker is busy")
                                    .setMessage(message + ". Assign anyway?")
                                    .setPositiveButton("Assign anyway", (d, w) -> assign(b, workerId, true, dlg))
                                    .setNegativeButton("Cancel", null)
                                    .show();
                        } else if (statusCode != 401) {
                            Ui.toast(BookingsActivity.this, message);
                        }
                    }
                });
    }

    private void confirmComplete(Booking b) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Mark " + b.code + " completed?")
                .setMessage("The worker finished this job. Cash payments are marked as paid and any referral or reward bonus is paid out.")
                .setPositiveButton("Mark completed", (d, w) -> {
                    progress.setVisibility(View.VISIBLE);
                    ApiClient.post(this, "booking_confirm.php", ApiClient.body("booking_id", b.id), new ApiClient.Callback() {
                        @Override public void onSuccess(JSONObject response) {
                            if (isFinishing()) return;
                            Ui.toast(BookingsActivity.this, response.optString("message", "Saved"));
                            load();
                        }

                        @Override public void onError(String message, int statusCode) {
                            if (isFinishing()) return;
                            progress.setVisibility(View.GONE);
                            if (statusCode != 401) Ui.toast(BookingsActivity.this, message);
                        }
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ------------------------------------------------------------ list helpers

    private static void chip(TextView tv, String text, String bg, String fg) {
        tv.setText(text);
        tv.setTextColor(Color.parseColor(fg));
        tv.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor(bg)));
    }

    private class Adapter extends RecyclerView.Adapter<Adapter.VH> {

        class VH extends RecyclerView.ViewHolder {
            final TextView code, status, service, whenTv, address, customer, price, pay, worker;
            final MaterialButton btn;

            VH(View v) {
                super(v);
                code = v.findViewById(R.id.bCode);
                status = v.findViewById(R.id.bStatus);
                service = v.findViewById(R.id.bService);
                whenTv = v.findViewById(R.id.bWhen);
                address = v.findViewById(R.id.bAddress);
                customer = v.findViewById(R.id.bCustomer);
                price = v.findViewById(R.id.bPrice);
                pay = v.findViewById(R.id.bPay);
                worker = v.findViewById(R.id.bWorker);
                btn = v.findViewById(R.id.bBtn);
            }
        }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_booking, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            Booking b = items.get(position);
            boolean assigned = b.workerId > 0 || !b.workerName.isEmpty();

            h.code.setText(b.code);
            h.service.setText(b.service);
            h.whenTv.setText(when.format(new Date(b.ts * 1000L)));
            h.address.setText(b.address);
            h.customer.setText(b.phone.isEmpty() ? b.customer : b.customer + "  ·  " + b.phone);
            h.price.setText("৳" + b.price);

            boolean paid = "paid".equals(b.payStatus);
            chip(h.pay, b.payMethod + (paid ? " · Paid" : " · Due"),
                    paid ? "#DCFCE7" : "#E2E8F0", paid ? "#166534" : "#475569");

            if ("completed".equals(b.status)) chip(h.status, "Completed", "#DCFCE7", "#166534");
            else if ("cancelled".equals(b.status)) chip(h.status, "Cancelled", "#FEE2E2", "#B91C1C");
            else if (b.finishedTs > 0) chip(h.status, "Finished", "#DCFCE7", "#166534");
            else if (b.startedTs > 0) chip(h.status, "In progress", "#EEF2FF", "#4F46E5");
            else if (assigned) chip(h.status, "Assigned", "#E0F2FE", "#0369A1");
            else chip(h.status, "Needs worker", "#FEF3C7", "#92400E");

            if (assigned) {
                h.worker.setVisibility(View.VISIBLE);
                h.worker.setText("Worker: " + b.workerName);
            } else {
                h.worker.setVisibility(View.GONE);
            }

            if ("upcoming".equals(b.status)) {
                h.btn.setVisibility(View.VISIBLE);
                if (b.finishedTs > 0) {
                    h.btn.setText("Mark completed");
                    h.btn.setOnClickListener(v -> confirmComplete(b));
                } else {
                    h.btn.setText(assigned ? "Change worker" : "Assign worker");
                    h.btn.setOnClickListener(v -> openWorkerSheet(b));
                }
            } else {
                h.btn.setVisibility(View.GONE);
            }
        }

        @Override
        public int getItemCount() { return items.size(); }
    }

    private interface OnWorker { void pick(Worker w); }

    private static class WorkerAdapter extends RecyclerView.Adapter<WorkerAdapter.VH> {
        private final List<Worker> workers;
        private final OnWorker onPick;

        WorkerAdapter(List<Worker> workers, OnWorker onPick) {
            this.workers = workers;
            this.onPick = onPick;
        }

        static class VH extends RecyclerView.ViewHolder {
            final TextView avatar, name, sub, chip;

            VH(View v) {
                super(v);
                avatar = v.findViewById(R.id.wAvatar);
                name = v.findViewById(R.id.wName);
                sub = v.findViewById(R.id.wSub);
                chip = v.findViewById(R.id.wChip);
            }
        }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_worker, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            Worker w = workers.get(position);
            h.avatar.setText(Ui.initial(w.name));
            h.name.setText(w.name);

            String rating = w.rating > 0 ? "★ " + w.rating : "New";
            String jobs = w.dayJobs == 0 ? "No jobs that day"
                    : w.dayJobs + (w.dayJobs == 1 ? " job that day" : " jobs that day");
            h.sub.setText(jobs + "  ·  " + rating + "  ·  " + w.done + " done");

            if (w.current) chip(h.chip, "Assigned", "#E0F2FE", "#0369A1");
            else if (w.free) chip(h.chip, "Free", "#DCFCE7", "#166534");
            else chip(h.chip, "Busy then", "#FEF3C7", "#92400E");

            h.itemView.setOnClickListener(v -> onPick.pick(w));
        }

        @Override
        public int getItemCount() { return workers.size(); }
    }
}
