package com.example.mymy;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class BannerAdapter extends RecyclerView.Adapter<BannerAdapter.VH> {

    public interface Listener { void onBanner(HomeContent.Banner banner); }

    private final List<HomeContent.Banner> items;
    private final Listener listener;

//    public final ImageView image;

    public BannerAdapter(List<HomeContent.Banner> items, Listener listener) {
        this.items = items;
        this.listener = listener;
//        this.image = image;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_banner, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        HomeContent.Banner b = items.get(position);
        float d = h.itemView.getResources().getDisplayMetrics().density;

        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(16 * d);
        bg.setColor(Color.parseColor(b.bgColor));
        h.itemView.setBackground(bg);

        h.line1.setText(b.line1);
        h.line2.setText(b.line2);
        h.line2.setTextColor(Color.parseColor(b.accentColor));
        h.tag.setText(b.tag);
        h.itemView.setOnClickListener(v -> listener.onBanner(b));
        ImageHelper.loadOrIcon(h.image, ImageView.ScaleType.FIT_END,
                ServiceIcons.forName(b.line1 + " " + b.line2), 26,
                ServiceIcons.WHITE_SOFT, "banner_", b.line1 + " " + b.line2);
    }

    @Override
    public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final TextView line1, line2, tag;
        final ImageView image;

        VH(@NonNull View v) {
            super(v);
            line1 = v.findViewById(R.id.tvBannerLine1);
            line2 = v.findViewById(R.id.tvBannerLine2);
            tag = v.findViewById(R.id.tvBannerTag);
            image = v.findViewById(R.id.ivBannerImage);
        }
    }
}