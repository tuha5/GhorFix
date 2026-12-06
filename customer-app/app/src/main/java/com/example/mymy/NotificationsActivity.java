package com.example.mymy;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;

public class NotificationsActivity extends AppCompatActivity {

    private final NotificationStore store = NotificationStore.get();
    private NotificationAdapter adapter;
    private View emptyState;
    private TextView tvMarkAll;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifications);
        getWindow().setStatusBarColor(Color.parseColor("#312E81"));

        emptyState = findViewById(R.id.emptyState);
        tvMarkAll = findViewById(R.id.tvMarkAll);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        RecyclerView rv = findViewById(R.id.rvNotifications);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new NotificationAdapter(this::updateState);
        rv.setAdapter(adapter);

        tvMarkAll.setOnClickListener(v -> {
            store.markAllRead(this);
            store.refresh(this, this::refresh);
        });

        // Swipe left or right to remove, with Undo
        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0,
                ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView,
                                  @NonNull RecyclerView.ViewHolder viewHolder,
                                  @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int pos = viewHolder.getBindingAdapterPosition();
                if (pos < 0) return;
                AppNotification removed = adapter.removeAt(pos);
                store.remove(removed);
                updateState();

                Snackbar.make(findViewById(R.id.root), "Notification removed", Snackbar.LENGTH_LONG)
                        .setAction("Undo", v -> {
                            store.restore(removed);
                            refresh();
                        }).show();
            }
        }).attachToRecyclerView(rv);

        refresh();
    }

    private void refresh() {
        adapter.setItems(store.getAll());
        updateState();
    }

    private void updateState() {
        emptyState.setVisibility(store.getAll().isEmpty() ? View.VISIBLE : View.GONE);
        boolean hasUnread = store.unreadCount() > 0;
        tvMarkAll.setEnabled(hasUnread);
        tvMarkAll.setAlpha(hasUnread ? 1f : 0.4f);
    }
}