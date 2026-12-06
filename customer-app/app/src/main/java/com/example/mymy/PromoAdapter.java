package com.example.mymy;

import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public class PromoAdapter extends RecyclerView.Adapter<PromoAdapter.VH> {

    public interface Listener { void onPromo(HomeContent.Promo promo); }

    private final List<HomeContent.Promo> items;
    private final boolean fullWidth;
    private final Listener listener;
    private final NumberFormat money = NumberFormat.getInstance(Locale.US);

    public PromoAdapter(List<HomeContent.Promo> items, boolean fullWidth, Listener listener) {
        this.items = items;
        this.fullWidth = fullWidth;
        this.listener = listener;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_promo_card, parent, false);
        float d = parent.getResources().getDisplayMetrics().density;

        ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) v.getLayoutParams();
        if (fullWidth) {
            lp.width = ViewGroup.LayoutParams.MATCH_PARENT;
            lp.rightMargin = 0;
            lp.bottomMargin = (int) (12 * d);
        } else {
            lp.width = (int) (260 * d);
        }
        v.setLayoutParams(lp);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        HomeContent.Promo p = items.get(position);

        h.title.setText(p.title);

        h.subtitle.setVisibility(p.subtitle == null || p.subtitle.isEmpty() ? View.GONE : View.VISIBLE);
        h.subtitle.setText(p.subtitle);

        if (p.oldPrice > 0) {
            h.oldPrice.setVisibility(View.VISIBLE);
            h.oldPrice.setText("৳" + money.format(p.oldPrice));
            h.oldPrice.setPaintFlags(h.oldPrice.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        } else {
            h.oldPrice.setVisibility(View.GONE);
        }
        h.price.setText("৳ " + money.format(p.price));

        if (p.ribbon != null) {
            h.ribbon.setVisibility(View.VISIBLE);
            h.ribbon.setText(p.ribbon);
        } else {
            h.ribbon.setVisibility(View.GONE);
        }

        h.terms.setOnClickListener(v -> new AlertDialog.Builder(v.getContext())
                .setTitle("Offer terms")
                .setMessage(p.terms)
                .setPositiveButton("OK", null)
                .show());

        View.OnClickListener open = v -> listener.onPromo(p);
        h.itemView.setOnClickListener(open);
        h.buy.setOnClickListener(open);
        ImageHelper.loadOrIcon(h.image, ImageView.ScaleType.FIT_END,
                ServiceIcons.forName(p.title), 24,
                ServiceIcons.WHITE_SOFT, "promo_", p.title);
    }

    @Override
    public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final TextView title, subtitle, oldPrice, price, ribbon, terms, buy;
        final ImageView image;

        VH(@NonNull View v) {
            super(v);
            title = v.findViewById(R.id.tvPromoTitle);
            subtitle = v.findViewById(R.id.tvPromoSubtitle);
            oldPrice = v.findViewById(R.id.tvPromoOldPrice);
            price = v.findViewById(R.id.tvPromoPrice);
            ribbon = v.findViewById(R.id.tvPromoRibbon);
            terms = v.findViewById(R.id.tvPromoTerms);
            buy = v.findViewById(R.id.btnPromoBuy);
            image = v.findViewById(R.id.ivPromoImage);
        }
    }
}