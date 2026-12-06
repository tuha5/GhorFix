package com.example.mymy;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class HomeCardAdapter extends RecyclerView.Adapter<HomeCardAdapter.VH> {

    public interface Listener { void onCard(HomeContent.Card card); }

    private final List<HomeContent.Card> items;
    private final Listener listener;

    public HomeCardAdapter(List<HomeContent.Card> items, Listener listener) {
        this.items = items;
        this.listener = listener;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_home_card, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        HomeContent.Card c = items.get(position);
        h.label.setText(c.label);

        if (c.badge != null) {
            h.badge.setVisibility(View.VISIBLE);
            h.badge.setText(c.badge);
        } else {
            h.badge.setVisibility(View.GONE);
        }

        ImageHelper.loadOrIcon(h.image, ImageView.ScaleType.CENTER_CROP,
                ServiceIcons.forName(c.label), 34, ServiceIcons.TEAL, "img_", c.label);

        h.itemView.setClickable(true);
        h.itemView.setOnClickListener(v -> listener.onCard(c));
    }

    @Override
    public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final TextView label, badge;
        final ImageView image;

        VH(@NonNull View v) {
            super(v);
            label = v.findViewById(R.id.tvHomeLabel);
            badge = v.findViewById(R.id.tvHomeBadge);
            image = v.findViewById(R.id.ivHomeImage);   // this line was missing
        }
    }
}