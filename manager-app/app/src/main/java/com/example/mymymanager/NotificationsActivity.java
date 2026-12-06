package com.example.mymymanager;

import android.content.Intent;
import android.os.Bundle;
import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** The notification list. Opening it marks everything as read. */
public class NotificationsActivity extends BaseActivity {

    private static class Item {
        String title, body, type;
        long ts;
        boolean unread;
    }

    private final List<Item> items = new ArrayList<>();
    private Adapter adapter;
    private RecyclerView list;
    private View empty;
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

        setContentView(R.layout.activity_notifications);
        list = findViewById(R.id.list);
        empty = findViewById(R.id.empty);
        progress = findViewById(R.id.progress);
        Ui.edgeToEdge(findViewById(R.id.root), findViewById(R.id.header), list);

        adapter = new Adapter();
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnTest).setOnClickListener(v -> sendTest());

        load();
    }

    private void load() {
        progress.setVisibility(View.VISIBLE);
        ApiClient.post(this, "staff_notifications.php", ApiClient.body("mark_read", true),
                new ApiClient.Callback() {
                    @Override public void onSuccess(JSONObject response) {
                        if (isFinishing()) return;
                        progress.setVisibility(View.GONE);
                        items.clear();
                        JSONArray arr = response.optJSONArray("items");
                        if (arr != null) {
                            for (int i = 0; i < arr.length(); i++) {
                                JSONObject o = arr.optJSONObject(i);
                                if (o == null) continue;
                                Item it = new Item();
                                it.title = o.optString("title");
                                it.body = o.optString("body");
                                it.type = o.optString("type");
                                it.ts = o.optLong("ts");
                                it.unread = o.optBoolean("unread");
                                items.add(it);
                            }
                        }
                        adapter.notifyDataSetChanged();
                        empty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
                    }

                    @Override public void onError(String message, int statusCode) {
                        if (isFinishing()) return;
                        progress.setVisibility(View.GONE);
                        if (statusCode != 401) Ui.toast(NotificationsActivity.this, message);
                    }
                });
    }

    private void sendTest() {
        ApiClient.post(this, "staff_test_push.php", ApiClient.body(), new ApiClient.Callback() {
            @Override public void onSuccess(JSONObject response) {
                if (isFinishing()) return;
                Ui.toast(NotificationsActivity.this, "Test sent. It should arrive in a few seconds.");
                load();
            }

            @Override public void onError(String message, int statusCode) {
                if (isFinishing()) return;
                if (statusCode != 401) Ui.toast(NotificationsActivity.this, message);
            }
        });
    }

    // ------------------------------------------------------------ list

    private class Adapter extends RecyclerView.Adapter<Adapter.VH> {

        class VH extends RecyclerView.ViewHolder {
            final ImageView icon;
            final TextView title, body, time;
            final View dot;

            VH(View v) {
                super(v);
                icon = v.findViewById(R.id.nIcon);
                title = v.findViewById(R.id.nTitle);
                body = v.findViewById(R.id.nBody);
                time = v.findViewById(R.id.nTime);
                dot = v.findViewById(R.id.nDot);
            }
        }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_notification, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            Item it = items.get(position);
            h.title.setText(it.title);
            h.body.setText(it.body);
            h.time.setText(DateUtils.getRelativeTimeSpanString(
                    it.ts * 1000L, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS));
            h.dot.setVisibility(it.unread ? View.VISIBLE : View.GONE);

            int iconRes = R.drawable.ic_notifications;
            if ("job_assigned".equals(it.type)) iconRes = R.drawable.ic_assignment;
            else if ("job_completed".equals(it.type)) iconRes = R.drawable.ic_check_circle;
            h.icon.setImageResource(iconRes);
        }

        @Override
        public int getItemCount() { return items.size(); }
    }
}
