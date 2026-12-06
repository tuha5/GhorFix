package com.example.mymymanager;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.json.JSONObject;

/**
 * Home screen after login. Different quick actions for Owner, Manager and Worker.
 * Numbers, unread count and permissions come from staff_dashboard.php, so they are always current.
 */
public class DashboardActivity extends BaseActivity {

    private SwipeRefreshLayout swipe;
    private GridLayout grid;
    private View bannerPending, dotUnread;
    private TextView tvAvatar, tvHello, tvName, tvRole, tvPending;
    private TextView tvStat1, tvStat2, tvStat3, tvLabel1, tvLabel2, tvLabel3;
    private String shownRole = "";
    private boolean canEdit = false;

    // Android 13+: asks "Allow notifications?" (nothing to do with the answer here)
    private final ActivityResultLauncher<String> askNotifications =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> { });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!Session.isLoggedIn(this)) {
            goToLogin();
            return;
        }

        setContentView(R.layout.activity_dashboard);
        Ui.edgeToEdge(findViewById(R.id.swipe), findViewById(R.id.header), findViewById(R.id.content));

        swipe = findViewById(R.id.swipe);
        grid = findViewById(R.id.grid);
        bannerPending = findViewById(R.id.bannerPending);
        dotUnread = findViewById(R.id.dotUnread);
        tvAvatar = findViewById(R.id.tvAvatar);
        tvHello = findViewById(R.id.tvHello);
        tvName = findViewById(R.id.tvName);
        tvRole = findViewById(R.id.tvRole);
        tvPending = findViewById(R.id.tvPending);
        tvStat1 = findViewById(R.id.tvStat1);
        tvStat2 = findViewById(R.id.tvStat2);
        tvStat3 = findViewById(R.id.tvStat3);
        tvLabel1 = findViewById(R.id.tvLabel1);
        tvLabel2 = findViewById(R.id.tvLabel2);
        tvLabel3 = findViewById(R.id.tvLabel3);

        swipe.setColorSchemeResources(R.color.brand);
        swipe.setOnRefreshListener(this::load);

        findViewById(R.id.btnBell).setOnClickListener(v ->
                startActivity(new Intent(this, NotificationsActivity.class)));
        findViewById(R.id.btnLogout).setOnClickListener(v -> confirmLogout());
        bannerPending.setOnClickListener(v -> openStaff());

        bindHeader();
        buildTiles();

        Push.createChannel(this);
        if (Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
        Push.registerDevice(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (swipe != null) load();      // fresh numbers every time the screen comes back
    }

    // ------------------------------------------------------------ data

    private void load() {

//        // ===== OFFLINE TEST (START) =====
//        if (LoginActivity.OFFLINE_TOKEN.equals(Session.token(this))) {
//            loadOffline();
//            return;
//        }
//        // ===== OFFLINE TEST (END) =====
//        swipe.setRefreshing(true);
        
        swipe.setRefreshing(true);
        ApiClient.post(this, "staff_dashboard.php", ApiClient.body(), new ApiClient.Callback() {
            @Override public void onSuccess(JSONObject r) {
                if (isFinishing() || isDestroyed()) return;
                swipe.setRefreshing(false);

                Session.saveProfile(DashboardActivity.this, r.optJSONObject("staff"));
                boolean newCanEdit = r.optBoolean("can_edit_content", false);
                String role = Session.role(DashboardActivity.this);

                if (!role.equals(shownRole) || newCanEdit != canEdit) {
                    canEdit = newCanEdit;
                    bindHeader();
                    buildTiles();
                }

                dotUnread.setVisibility(r.optInt("unread", 0) > 0 ? View.VISIBLE : View.GONE);
                showStats(role, r.optJSONObject("stats"));
            }

            @Override public void onError(String message, int statusCode) {
                if (isFinishing() || isDestroyed()) return;
                swipe.setRefreshing(false);
                if (statusCode != 401) Ui.toast(DashboardActivity.this, message);
            }
        });
    }

//    // ===== OFFLINE TEST (START) =====
//    private void loadOffline() {
//        swipe.setRefreshing(false);
//        String role = Session.role(this);
//        if (!role.equals(shownRole)) {
//            canEdit = !Session.ROLE_WORKER.equals(role);
//            bindHeader();
//            buildTiles();
//        }
//        try {
//            JSONObject st = new JSONObject();
//            st.put("today", 3);
//            st.put("need_worker", 2);
//            st.put("staff_count", 4);
//            st.put("pending", 1);
//            st.put("upcoming", 5);
//            st.put("done", 12);
//            showStats(role, st);
//        } catch (Exception ignored) { }
//    }
//    // ===== OFFLINE TEST (END) =====

    private void showStats(String role, JSONObject stats) {
        if (stats == null) return;
        if (Session.ROLE_WORKER.equals(role)) {
            tvStat1.setText(String.valueOf(stats.optInt("today")));
            tvStat2.setText(String.valueOf(stats.optInt("upcoming")));
            tvStat3.setText(String.valueOf(stats.optInt("done")));
            return;
        }

        tvStat1.setText(String.valueOf(stats.optInt("today")));
        tvStat2.setText(String.valueOf(stats.optInt("need_worker")));
        tvStat3.setText(String.valueOf(stats.optInt("staff_count")));

        int pending = stats.optInt("pending");
        if (pending > 0) {
            tvPending.setText(pending + (pending == 1 ? " person is" : " people are") + " waiting for approval");
            bannerPending.setVisibility(View.VISIBLE);
        } else {
            bannerPending.setVisibility(View.GONE);
        }
    }

    // ------------------------------------------------------------ header and tiles

    private void bindHeader() {
        String role = Session.role(this);
        shownRole = role;

        String name = Session.name(this);
        tvAvatar.setText(Ui.initial(name));
        tvHello.setText(Ui.greeting());
        tvName.setText(name);

        String label = Session.ROLE_OWNER.equals(role) ? "Owner"
                : Session.ROLE_MANAGER.equals(role) ? "Manager" : "Worker";
        String category = Session.category(this);
        if (!Session.ROLE_OWNER.equals(role) && !category.isEmpty()) label += "  ·  " + category;
        tvRole.setText(label);

        if (Session.ROLE_WORKER.equals(role)) {
            tvLabel1.setText("Today");
            tvLabel2.setText("Upcoming");
            tvLabel3.setText("Done");
            bannerPending.setVisibility(View.GONE);
        } else {
            tvLabel1.setText("Today's jobs");
            tvLabel2.setText("Need a worker");
            tvLabel3.setText(Session.ROLE_OWNER.equals(role) ? "Staff" : "My workers");
        }
    }

    private void buildTiles() {
        grid.removeAllViews();
        String role = Session.role(this);

        if (Session.ROLE_OWNER.equals(role)) {
            addAction(R.drawable.ic_assignment, "Bookings", "See, assign and track every job", this::openBookings);
            addAction(R.drawable.ic_local_offer, "Prices", "Services and rates", this::openPrices);
            addAction(R.drawable.ic_campaign, "Home content", "Banners, offers and category cards", this::openHomeContent);
            addAction(R.drawable.ic_group, "Staff", "Managers and workers", this::openStaff);
            addAction(R.drawable.ic_credit_card, "Payments", "Verify bKash and Nagad", this::openPayments);
            addAction(R.drawable.ic_settings, "Settings", "bKash/Nagad numbers and rewards", this::openSettings);
        } else if (Session.ROLE_MANAGER.equals(role)) {
            addAction(R.drawable.ic_assignment, "Jobs to assign", "New bookings in your field", this::openBookings);
            addAction(R.drawable.ic_group, "My workers", "Approve and manage", this::openStaff);
            if (canEdit) {
                addAction(R.drawable.ic_local_offer, "Prices", "Services and rates", this::openPrices);
                addAction(R.drawable.ic_campaign, "Home content", "Banners, offers and category cards", this::openHomeContent);
                addAction(R.drawable.ic_local_offer, "Service Catalog", "Edit section & option prices",
                        this::openCatalog);
            }
        } else {
            addAction(R.drawable.ic_assignment, "My jobs", "Jobs given to you", this::openMyJobs);
        }
    }

    private void openCatalog() {
        startActivity(new Intent(this, CatalogActivity.class));
    }

    private void openPrices() {
        startActivity(new Intent(this, PricesActivity.class));
    }

    private void openHomeContent() {
        startActivity(new Intent(this, HomeContentActivity.class));
    }

    private void openSettings() {
        startActivity(new Intent(this, SettingsActivity.class));
    }

    private void addAction(int iconRes, String title, String subtitle, Runnable onClick) {
        View tile = getLayoutInflater().inflate(R.layout.item_action, grid, false);
        ((ImageView) tile.findViewById(R.id.actionIcon)).setImageResource(iconRes);
        ((TextView) tile.findViewById(R.id.actionTitle)).setText(title);
        ((TextView) tile.findViewById(R.id.actionSub)).setText(subtitle);
        tile.setOnClickListener(v -> onClick.run());

        GridLayout.LayoutParams lp = new GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED, 1f), GridLayout.spec(GridLayout.UNDEFINED, 1f));
        lp.width = 0;
        int m = Ui.dp(this, 6);
        lp.setMargins(m, m, m, m);
        tile.setLayoutParams(lp);
        grid.addView(tile);
    }

    private void openPayments() {
        startActivity(new Intent(this, PaymentsActivity.class));
    }

    private void openMyJobs() {
        startActivity(new Intent(this, WorkerJobsActivity.class));
    }

    private void openBookings() {
        startActivity(new Intent(this, BookingsActivity.class));
    }

    private void openStaff() {
        startActivity(new Intent(this, StaffActivity.class));
    }

    private void comingSoon(int step) {
        Ui.toast(this, "This screen arrives in Step " + step);
    }

    // ------------------------------------------------------------ logout

    private void confirmLogout() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Log out?")
                .setMessage("You will stop receiving job notifications on this phone.")
                .setPositiveButton("Log out", (d, w) -> logout())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void logout() {
        // The token is attached when post() is called, so it is safe to clear right after
        ApiClient.post(this, "staff_logout.php", ApiClient.body(), new ApiClient.Callback() {
            @Override public void onSuccess(JSONObject response) { }
            @Override public void onError(String message, int statusCode) { }
        });
        Session.clear(this);
        goToLogin();
    }

    private void goToLogin() {
        Intent i = new Intent(this, LoginActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }
}
