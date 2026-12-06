package com.example.mymy;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class WalletAdapter extends RecyclerView.Adapter<WalletAdapter.VH> {

    private final List<WalletEntry> items = new ArrayList<>();
    private final NumberFormat money = NumberFormat.getInstance(Locale.US);

    public void setItems(List<WalletEntry> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    private String label(String type) {
        switch (type) {
            case "referral_bonus": return "Referral bonus";
            case "online_reward":  return "Pay-online reward";
            case "payment":        return "Used on a booking";
            case "refund":         return "Refund";
            case "topup":          return "Top-up";
            default:               return "Wallet adjustment";
        }
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_wallet_entry, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        WalletEntry e = items.get(position);
        h.title.setText(e.note != null && !e.note.isEmpty() ? e.note : label(e.type));
        h.date.setText(e.date);
        boolean credit = e.amount >= 0;
        h.amount.setText((credit ? "+৳" : "-৳") + money.format(Math.abs(e.amount)));
        h.amount.setTextColor(Color.parseColor(credit ? "#2E7D32" : "#DC2626"));
    }

    @Override
    public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final TextView title, date, amount;
        VH(@NonNull View v) {
            super(v);
            title = v.findViewById(R.id.tvTitle);
            date = v.findViewById(R.id.tvDate);
            amount = v.findViewById(R.id.tvAmount);
        }
    }
}