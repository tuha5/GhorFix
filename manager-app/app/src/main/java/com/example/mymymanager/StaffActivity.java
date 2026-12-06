package com.example.mymymanager;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Owner: all staff. Manager: the workers of their own field. */
public class StaffActivity extends BaseActivity {

    private static class Member {
        int id;
        String name, phone, role, category, approval;
        boolean active;
    }

    private final List<Member> all = new ArrayList<>();
    private final List<Member> shown = new ArrayList<>();
    private Adapter adapter;
    private MaterialButtonToggleGroup toggleFilter;
    private View empty;
    private ProgressBar progress;
    private TextView tvEmpty;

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

        setContentView(R.layout.activity_staff);
        RecyclerView list = findViewById(R.id.list);
        Ui.edgeToEdge(findViewById(R.id.root), findViewById(R.id.header), list);

        toggleFilter = findViewById(R.id.toggleFilter);
        empty = findViewById(R.id.empty);
        progress = findViewById(R.id.progress);
        tvEmpty = findViewById(R.id.tvEmpty);

        // A manager only ever sees workers, so the "Managers" filter makes no sense for them
        if (Session.ROLE_MANAGER.equals(Session.role(this))) {
            ((TextView) findViewById(R.id.tvTitle)).setText("My workers");
            findViewById(R.id.btnFManagers).setVisibility(View.GONE);
        }

        adapter = new Adapter();
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        toggleFilter.check(R.id.btnFAll);
        toggleFilter.addOnButtonCheckedListener((g, id, checked) -> { if (checked) applyFilter(); });
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        load();
    }

    // ------------------------------------------------------------ data

    private void load() {
        progress.setVisibility(View.VISIBLE);
        ApiClient.post(this, "staff_list.php", ApiClient.body(), new ApiClient.Callback() {
            @Override public void onSuccess(JSONObject response) {
                if (isFinishing()) return;
                progress.setVisibility(View.GONE);
                all.clear();
                JSONArray arr = response.optJSONArray("items");
                if (arr != null) {
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject o = arr.optJSONObject(i);
                        if (o == null) continue;
                        Member m = new Member();
                        m.id = o.optInt("id");
                        m.name = o.optString("name");
                        m.phone = o.optString("phone");
                        m.role = o.optString("role");
                        m.category = o.optString("category");
                        m.approval = o.optString("approval");
                        m.active = o.optBoolean("active");
                        all.add(m);
                    }
                }
                applyFilter();
            }

            @Override public void onError(String message, int statusCode) {
                if (isFinishing()) return;
                progress.setVisibility(View.GONE);
                if (statusCode != 401) Ui.toast(StaffActivity.this, message);
            }
        });
    }

    private void applyFilter() {
        int f = toggleFilter.getCheckedButtonId();
        shown.clear();
        for (Member m : all) {
            boolean pending = "pending".equals(m.approval);
            if (f == R.id.btnFPending && !pending) continue;
            if (f == R.id.btnFManagers && !"manager".equals(m.role)) continue;
            if (f == R.id.btnFWorkers && !"worker".equals(m.role)) continue;
            shown.add(m);
        }
        adapter.notifyDataSetChanged();

        tvEmpty.setText(f == R.id.btnFPending ? "Nobody is waiting for approval" : "Nobody here yet");
        empty.setVisibility(shown.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void act(Member m, String action, String newPassword) {
        progress.setVisibility(View.VISIBLE);
        JSONObject body = ApiClient.body("staff_id", m.id, "action", action);
        if (newPassword != null) {
            try { body.put("new_password", newPassword); } catch (Exception ignored) { }
        }
        ApiClient.post(this, "staff_update.php", body, new ApiClient.Callback() {
            @Override public void onSuccess(JSONObject response) {
                if (isFinishing()) return;
                Ui.toast(StaffActivity.this, response.optString("message", "Saved"));
                load();
            }

            @Override public void onError(String message, int statusCode) {
                if (isFinishing()) return;
                progress.setVisibility(View.GONE);
                if (statusCode != 401) Ui.toast(StaffActivity.this, message);
            }
        });
    }

    private void confirm(String title, String message, String yes, Runnable onYes) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(yes, (d, w) -> onYes.run())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void askNewPassword(Member m) {
        EditText et = new EditText(this);
        et.setHint("New password (8+ characters)");
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        FrameLayout box = new FrameLayout(this);
        int pad = Ui.dp(this, 20);
        box.setPadding(pad, Ui.dp(this, 8), pad, 0);
        box.addView(et);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Reset password for " + m.name)
                .setMessage("They will be logged out. Tell them the new password in person or by phone.")
                .setView(box)
                .setPositiveButton("Save", (d, w) -> {
                    String pw = et.getText().toString().trim();
                    if (pw.length() < 8) Ui.toast(this, "Use at least 8 characters");
                    else act(m, "reset_password", pw);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ------------------------------------------------------------ list

    private void chip(TextView tv, String text, String bg, String fg) {
        tv.setText(text);
        tv.setTextColor(Color.parseColor(fg));
        tv.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor(bg)));
    }

    private class Adapter extends RecyclerView.Adapter<Adapter.VH> {

        class VH extends RecyclerView.ViewHolder {
            final TextView avatar, name, sub, role, status;
            final MaterialButton b1, b2;

            VH(View v) {
                super(v);
                avatar = v.findViewById(R.id.sAvatar);
                name = v.findViewById(R.id.sName);
                sub = v.findViewById(R.id.sSub);
                role = v.findViewById(R.id.sRole);
                status = v.findViewById(R.id.sStatus);
                b1 = v.findViewById(R.id.sBtn1);
                b2 = v.findViewById(R.id.sBtn2);
            }
        }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_staff, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            Member m = shown.get(position);
            h.avatar.setText(Ui.initial(m.name));
            h.name.setText(m.name);
            h.sub.setText(m.category.isEmpty() ? m.phone : m.phone + "  ·  " + m.category);

            if ("manager".equals(m.role)) chip(h.role, "Manager", "#EEF2FF", "#4F46E5");
            else chip(h.role, "Worker", "#E0F2FE", "#0369A1");

            h.b1.setVisibility(View.VISIBLE);
            h.b2.setVisibility(View.VISIBLE);

            if ("pending".equals(m.approval)) {
                chip(h.status, "Waiting for approval", "#FEF3C7", "#92400E");
                h.b1.setText("Approve");
                h.b1.setOnClickListener(v -> act(m, "approve", null));
                h.b2.setText("Reject");
                h.b2.setOnClickListener(v -> confirm("Reject " + m.name + "?",
                        "They will not be able to log in.", "Reject", () -> act(m, "reject", null)));
            } else if ("rejected".equals(m.approval)) {
                chip(h.status, "Rejected", "#FEE2E2", "#B91C1C");
                h.b1.setText("Approve");
                h.b1.setOnClickListener(v -> act(m, "approve", null));
                h.b2.setVisibility(View.GONE);
            } else {
                if (m.active) {
                    chip(h.status, "Active", "#DCFCE7", "#166534");
                    h.b1.setText("Switch off");
                    h.b1.setOnClickListener(v -> confirm("Switch off " + m.name + "?",
                            "They will be logged out and cannot log in until you switch them on.",
                            "Switch off", () -> act(m, "deactivate", null)));
                } else {
                    chip(h.status, "Switched off", "#E2E8F0", "#475569");
                    h.b1.setText("Switch on");
                    h.b1.setOnClickListener(v -> act(m, "activate", null));
                }
                h.b2.setText("Reset password");
                h.b2.setOnClickListener(v -> askNewPassword(m));
            }
        }

        @Override
        public int getItemCount() { return shown.size(); }
    }
}
