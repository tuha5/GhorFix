package com.example.mymy;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class PestServiceAdapter extends RecyclerView.Adapter<PestServiceAdapter.VH> {

    public interface OnOptionsClick {
        void onClick(PestService service);
    }

    private final List<PestService> items = new ArrayList<>();
    private final OnOptionsClick listener;
    private String category = null;   // e.g. "Cockroaches", tried as the second image name
    private String fallback = null;   // e.g. "pest_control", the last image name tried

    public PestServiceAdapter(OnOptionsClick listener) {
        this.listener = listener;
    }

    public void setCategory(String name) { category = name; }

    public void setFallback(String name) { fallback = name; }

    public void setItems(List<PestService> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_pest_service, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        PestService s = items.get(position);
        h.title.setText(s.title);
        h.desc.setText(s.description);
        h.price.setText("Starting from ৳" + s.price);
        h.options.setText(s.options + " Options  ➜");
        h.options.setOnClickListener(v -> listener.onClick(s));

        // Tries img_<title>, then img_<category>, then img_<fallback>; keeps the placeholder if none exist
        ImageHelper.load(h.image, ImageView.ScaleType.CENTER_CROP, "img_", s.title, category, fallback);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView title, desc, price, options;
        final ImageView image;

        VH(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.tvServiceTitle);
            desc = itemView.findViewById(R.id.tvServiceDesc);
            price = itemView.findViewById(R.id.tvServicePrice);
            options = itemView.findViewById(R.id.btnOptions);
            image = itemView.findViewById(R.id.ivServiceImage);
        }
    }
}