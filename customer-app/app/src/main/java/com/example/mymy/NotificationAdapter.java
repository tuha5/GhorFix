package com.example.mymy;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.VH> {

    private final List<AppNotification> items = new ArrayList<>();
    private final Runnable onChange;
    private final SimpleDateFormat time = new SimpleDateFormat("d MMM, h:mm a", Locale.ENGLISH);

    public NotificationAdapter(Runnable onChange) { this.onChange = onChange; }

    public void setItems(List<AppNotification> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    public AppNotification removeAt(int pos) {
        AppNotification n = items.remove(pos);
        notifyItemRemoved(pos);
        return n;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_notification, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        AppNotification n = items.get(position);
        h.title.setText(n.title);
        h.message.setText(n.message);
        h.time.setText(time.format(new Date(n.timeMillis)));
        h.unreadDot.setVisibility(n.read ? View.GONE : View.VISIBLE);
        h.title.setAlpha(n.read ? 0.7f : 1f);

        int icon; String tint;
        switch (n.type) {
            case PAYMENT: icon = R.drawable.ic_payment;       tint = "#2563EB"; break;
            case REWARD:  icon = R.drawable.ic_wallet;        tint = "#D97706"; break;
            case OFFER:   icon = R.drawable.ic_gift;          tint = "#DB2777"; break;
            case BOOKING: icon = R.drawable.ic_receipt;       tint = "#312E81"; break;
            default:      icon = R.drawable.ic_notifications; tint = "#64748B"; break;
        }
        h.icon.setImageResource(icon);
        h.icon.setColorFilter(Color.parseColor(tint));

        h.itemView.setOnClickListener(v -> {
            if (!n.read) {
                NotificationStore.get().markRead(v.getContext(), n);
                notifyItemChanged(position);
                if (onChange != null) onChange.run();
            }
        });
    }

    @Override
    public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final ImageView icon;
        final TextView title, message, time;
        final View unreadDot;
        VH(@NonNull View v) {
            super(v);
            icon = v.findViewById(R.id.ivIcon);
            title = v.findViewById(R.id.tvTitle);
            message = v.findViewById(R.id.tvMessage);
            time = v.findViewById(R.id.tvTime);
            unreadDot = v.findViewById(R.id.unreadDot);
        }
    }
}