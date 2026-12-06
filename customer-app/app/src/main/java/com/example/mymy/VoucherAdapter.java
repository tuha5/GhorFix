package com.example.mymy;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class VoucherAdapter extends RecyclerView.Adapter<VoucherAdapter.VH> {

    private final List<Voucher> items = new ArrayList<>();

    public void setItems(List<Voucher> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_voucher, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Voucher voucher = items.get(position);
        h.title.setText(voucher.title);
        h.expiry.setText(voucher.expiry);
        h.itemView.setAlpha(voucher.used ? 0.5f : 1f);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView title, expiry;

        VH(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.tvVoucherTitle);
            expiry = itemView.findViewById(R.id.tvVoucherExpiry);
        }
    }
}