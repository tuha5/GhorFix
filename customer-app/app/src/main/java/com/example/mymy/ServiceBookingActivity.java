package com.example.mymy;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

import java.text.NumberFormat;
import java.util.Locale;

public class ServiceBookingActivity extends AppCompatActivity {

    public static final String EXTRA_NAME = "name";
    public static final String EXTRA_KIND = "kind";
    public static final String EXTRA_BASE = "base";
    public static final String EXTRA_PRESET = "preset";
    public static final String EXTRA_PROMO = "promo";

    /** Open the options screen for a service by name */
    public static void open(Context c, String name) {
        open(c, name, "", 0);
    }

    /** kind = "ac" / "size" for the AC and Pest lists, base = starting price from the list */
    public static void open(Context c, String name, String kind, int base) {
        Intent i = new Intent(c, ServiceBookingActivity.class);
        i.putExtra(EXTRA_NAME, name);
        i.putExtra(EXTRA_KIND, kind);
        i.putExtra(EXTRA_BASE, base);
        c.startActivity(i);
    }

    public static void openWithOffer(Context c, String name, String preset, int promoPct) {
        Intent i = new Intent(c, ServiceBookingActivity.class);
        i.putExtra(EXTRA_NAME, name);
        i.putExtra(EXTRA_PRESET, preset);
        i.putExtra(EXTRA_PROMO, promoPct);
        c.startActivity(i);
    }

    private final NumberFormat money = NumberFormat.getInstance(Locale.US);
    private ServiceCatalog.Config config;
    private int[] selected;
    private int promoPct = 0;
    private String name, kind, presetStr;
    private int baseExtra;
    private TextView tvTotal;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_service_booking);
        getWindow().setStatusBarColor(Color.parseColor("#312E81"));

        name = getIntent().getStringExtra(EXTRA_NAME);
        if (name == null) name = "Service";
        kind = getIntent().getStringExtra(EXTRA_KIND);
        if (kind == null) kind = "";
        baseExtra = getIntent().getIntExtra(EXTRA_BASE, 0);
        promoPct = getIntent().getIntExtra(EXTRA_PROMO, 0);
        presetStr = getIntent().getStringExtra(EXTRA_PRESET);

        tvTotal = findViewById(R.id.tvTotal);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnBreakdown).setOnClickListener(v -> { if (config != null) showBreakdown(); });
        findViewById(R.id.btnNext).setOnClickListener(v -> { if (config != null) goToCheckout(); });

        if ("ac".equals(kind) || "size".equals(kind)) {
            // Fixed item lists (AcServiceActivity / PestGardeningActivity): pricing stays local.
            onConfigReady(ServiceCatalog.build(name, kind, baseExtra));
        } else {
            // Everything else: fetch the live, owner-editable pricing from the server.
            findViewById(R.id.btnNext).setEnabled(false);
            ApiClient.post(this, "service_catalog_get.php", ApiClient.body("service", name),
                    new ApiClient.Callback() {
                        @Override public void onSuccess(JSONObject r) {
                            if (isFinishing()) return;
                            onConfigReady(ServiceCatalog.fromJson(name, r));
                        }
                        @Override public void onError(String message, int statusCode) {
                            if (isFinishing()) return;
                            Toast.makeText(ServiceBookingActivity.this, message, Toast.LENGTH_LONG).show();
                            finish();
                        }
                    });
        }
    }

    private void onConfigReady(ServiceCatalog.Config c) {
        config = c;
        selected = new int[config.sections.size()];
        for (int i = 0; i < selected.length; i++) {
            selected[i] = config.sections.get(i).defaultIndex;
        }

        ImageHelper.loadOrIcon((ImageView) findViewById(R.id.ivHero),
                ImageView.ScaleType.CENTER_CROP, ServiceIcons.forName(config.name), 56,
                ServiceIcons.WHITE, "hero_", config.name, "default");

        applyPreset(presetStr);

        ((TextView) findViewById(R.id.tvTitle)).setText(config.name);
        ((TextView) findViewById(R.id.tvRating)).setText("★ " + config.rating + "  (" + config.bookings + ")");
        findViewById(R.id.btnNext).setEnabled(true);

        renderSections();
        updateTotal();
    }

    /** preset format:  "Key=Label;Key2=Label2"  (key = section key, label = option label) */
    private void applyPreset(String preset) {
        if (preset == null || preset.isEmpty()) return;
        for (String pair : preset.split(";")) {
            String[] kv = pair.split("=", 2);
            if (kv.length < 2) continue;
            for (int s = 0; s < config.sections.size(); s++) {
                ServiceCatalog.Section sec = config.sections.get(s);
                if (!sec.key.equalsIgnoreCase(kv[0].trim())) continue;
                for (int o = 0; o < sec.options.size(); o++) {
                    if (sec.options.get(o).label.equalsIgnoreCase(kv[1].trim())) selected[s] = o;
                }
            }
        }
    }

    private int finalTotal() {
        int t = config.total(selected);
        return promoPct > 0 ? (int) Math.round(t * (100 - promoPct) / 100.0) : t;
    }

    // ------------------------------------------------------------ rendering

    private void renderSections() {
        LinearLayout root = findViewById(R.id.sectionContainer);
        root.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);

        for (int s = 0; s < config.sections.size(); s++) {
            final int si = s;
            ServiceCatalog.Section sec = config.sections.get(s);

            View block = inflater.inflate(
                    sec.cards ? R.layout.item_section_radio : R.layout.item_section_chips, root, false);
            ((TextView) block.findViewById(R.id.tvSectionTitle)).setText(sec.title);

            TextView hint = block.findViewById(R.id.tvSectionHint);
            if (sec.hint != null) {
                hint.setText(sec.hint);
                hint.setVisibility(View.VISIBLE);
            }

            LinearLayout box = block.findViewById(sec.cards ? R.id.cardContainer : R.id.chipContainer);

            for (int o = 0; o < sec.options.size(); o++) {
                final int oi = o;
                ServiceCatalog.Option opt = sec.options.get(o);
                View item;

                if (sec.cards) {
                    item = inflater.inflate(R.layout.item_radio_card, box, false);
                    ((TextView) item.findViewById(R.id.tvCardTitle)).setText(opt.label);

                    TextView badge = item.findViewById(R.id.tvCardBadge);
                    if (opt.badge != null) {
                        badge.setText(opt.badge);
                        badge.setVisibility(View.VISIBLE);
                    }

                    TextView tag = item.findViewById(R.id.tvCardTag);
                    if (opt.discountPct > 0) {
                        tag.setText(opt.discountPct + "% Off per visit");
                        tag.setVisibility(View.VISIBLE);
                    } else if (opt.add > 0) {
                        tag.setText("৳" + money.format(opt.add));
                        tag.setVisibility(View.VISIBLE);
                    }

                    TextView bullets = item.findViewById(R.id.tvCardBullets);
                    if (opt.bullets != null) {
                        StringBuilder sb = new StringBuilder();
                        for (int b = 0; b < opt.bullets.length; b++) {
                            if (b > 0) sb.append("\n");
                            sb.append("•  ").append(opt.bullets[b]);
                        }
                        bullets.setText(sb.toString());
                        bullets.setVisibility(View.VISIBLE);
                    }
                    makeCardTappable(item, v -> {
                        selected[si] = oi;
                        styleCards(box, si);
                        updateTotal();
                    });
                } else {
                    item = inflater.inflate(R.layout.item_choice_chip, box, false);
                    ((TextView) item.findViewById(R.id.tvChipLabel)).setText(opt.label);

                    TextView badge = item.findViewById(R.id.tvChipBadge);
                    if (opt.badge != null) {
                        badge.setText(opt.badge);
                        badge.setVisibility(View.VISIBLE);
                    }
                    item.findViewById(R.id.tvChipLabel).setOnClickListener(v -> {
                        selected[si] = oi;
                        styleChips(box, si);
                        updateTotal();
                    });
                }
                box.addView(item);
            }

            if (sec.cards) styleCards(box, si);
            else styleChips(box, si);
            root.addView(block);
        }
    }

    /** Makes the whole card respond to taps, even if inner views were marked clickable in the XML */
    private static void makeCardTappable(View card, View.OnClickListener listener) {
        disableChildTaps(card);
        card.setClickable(true);
        card.setFocusable(true);
        card.setOnClickListener(listener);
    }

    private static void disableChildTaps(View v) {
        if (!(v instanceof android.view.ViewGroup)) return;
        android.view.ViewGroup g = (android.view.ViewGroup) v;
        for (int i = 0; i < g.getChildCount(); i++) {
            View child = g.getChildAt(i);
            child.setClickable(false);
            child.setFocusable(false);
            disableChildTaps(child);
        }
    }

    private void styleChips(LinearLayout box, int sectionIndex) {
        for (int i = 0; i < box.getChildCount(); i++) {
            TextView label = box.getChildAt(i).findViewById(R.id.tvChipLabel);
            boolean sel = i == selected[sectionIndex];
            label.setBackgroundResource(sel ? R.drawable.bg_choice_selected : R.drawable.bg_choice);
            label.setTextColor(Color.parseColor(sel ? "#FFFFFF" : "#0F172A"));
        }
    }

    private void styleCards(LinearLayout box, int sectionIndex) {
        for (int i = 0; i < box.getChildCount(); i++) {
            View card = box.getChildAt(i);
            boolean sel = i == selected[sectionIndex];
            card.setBackgroundResource(sel ? R.drawable.bg_card_option_selected : R.drawable.bg_card_option);
            ((ImageView) card.findViewById(R.id.ivRadio))
                    .setImageResource(sel ? R.drawable.ic_radio_on : R.drawable.ic_radio_off);
        }
    }

    private void updateTotal() {
        tvTotal.setText("৳" + money.format(finalTotal()));
    }

    // ------------------------------------------------------------ actions

    private String summary() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < config.sections.size(); i++) {
            ServiceCatalog.Section sec = config.sections.get(i);
            if (i > 0) sb.append("  •  ");
            sb.append(sec.key).append(": ").append(sec.options.get(selected[i]).label);
        }
        return sb.toString();
    }

    private void showBreakdown() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < config.sections.size(); i++) {
            ServiceCatalog.Section sec = config.sections.get(i);
            ServiceCatalog.Option opt = sec.options.get(selected[i]);
            sb.append(sec.key).append(": ").append(opt.label);
            if (opt.add > 0) sb.append("   ৳").append(money.format(opt.add));
            sb.append("\n");
        }
        int discount = config.discountPct(selected);
        if (discount > 0) {
            int saved = config.subtotal(selected) - config.total(selected);
            sb.append("\nDiscount (").append(discount).append("%): -৳").append(money.format(saved)).append("\n");
        }
        sb.append("\nTotal: ৳").append(money.format(finalTotal()));
        if (promoPct > 0) sb.append("\nOffer (").append(promoPct).append("% off) applied\n");

        new AlertDialog.Builder(this)
                .setTitle("Price details")
                .setMessage(sb.toString())
                .setPositiveButton("OK", null)
                .show();
    }

    private void goToCheckout() {
        String details = summary();
        if (promoPct > 0) details += "  •  Offer: " + promoPct + "% off";
        Intent i = new Intent(this, CheckoutActivity.class);
        i.putExtra(CheckoutActivity.EXTRA_NAME, config.name);
        i.putExtra(CheckoutActivity.EXTRA_DETAILS, details);
        i.putExtra(CheckoutActivity.EXTRA_TOTAL, finalTotal());
        i.putExtra(CheckoutActivity.EXTRA_SELECTED, selected);
        i.putExtra(CheckoutActivity.EXTRA_BASE, config.base);
        startActivity(i);
    }
}
