package com.example.mymymanager;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.switchmaterial.SwitchMaterial;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Owner only: edit Home banners, offers and category sections without touching SQL. */
public class HomeContentActivity extends BaseActivity {

    private final List<JSONObject> banners = new ArrayList<>();
    private final List<JSONObject> promos = new ArrayList<>();
    private final List<JSONObject> sections = new ArrayList<>();

    private MaterialButtonToggleGroup toggleTab;
    private RecyclerView list;
    private ProgressBar progress;
    private BannerAdapter bannerAdapter;
    private PromoAdapter promoAdapter;
    private SectionAdapter sectionAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!Session.isLoggedIn(this) || !Session.ROLE_OWNER.equals(Session.role(this))) {
            finish();
            return;
        }

        setContentView(R.layout.activity_home_content);
        Ui.edgeToEdge(findViewById(R.id.root), findViewById(R.id.header), findViewById(R.id.list));
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        toggleTab = findViewById(R.id.toggleTab);
        list = findViewById(R.id.list);
        progress = findViewById(R.id.progress);
        list.setLayoutManager(new LinearLayoutManager(this));

        bannerAdapter = new BannerAdapter();
        promoAdapter = new PromoAdapter();
        sectionAdapter = new SectionAdapter();

        toggleTab.check(R.id.btnTab1);
        toggleTab.addOnButtonCheckedListener((g, id, checked) -> { if (checked) showTab(); });

        findViewById(R.id.btnAdd).setOnClickListener(v -> addBlank());
        findViewById(R.id.btnSave).setOnClickListener(v -> save());

        load();
    }

    private String currentTab() {
        int id = toggleTab.getCheckedButtonId();
        if (id == R.id.btnTab2) return "promos";
        if (id == R.id.btnTab3) return "sections";
        return "banners";
    }

    private void showTab() {
        switch (currentTab()) {
            case "promos": list.setAdapter(promoAdapter); break;
            case "sections": list.setAdapter(sectionAdapter); break;
            default: list.setAdapter(bannerAdapter);
        }
    }

    private void load() {
        progress.setVisibility(View.VISIBLE);
        ApiClient.post(this, "staff_home_get.php", ApiClient.body(), new ApiClient.Callback() {
            @Override public void onSuccess(JSONObject r) {
                if (isFinishing()) return;
                progress.setVisibility(View.GONE);
                fill(banners, r.optJSONArray("banners"));
                fill(promos, r.optJSONArray("promos"));
                fill(sections, r.optJSONArray("sections"));
                bannerAdapter.notifyDataSetChanged();
                promoAdapter.notifyDataSetChanged();
                sectionAdapter.notifyDataSetChanged();
                showTab();
            }

            @Override public void onError(String message, int statusCode) {
                if (isFinishing()) return;
                progress.setVisibility(View.GONE);
                if (statusCode != 401) Ui.toast(HomeContentActivity.this, message);
            }
        });
    }

    private void fill(List<JSONObject> target, JSONArray arr) {
        target.clear();
        for (int i = 0; arr != null && i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null) target.add(o);
        }
    }

    private void addBlank() {
        JSONObject o = new JSONObject();
        try { o.put("active", true); } catch (JSONException ignored) { }
        switch (currentTab()) {
            case "promos":
                promos.add(o);
                promoAdapter.notifyItemInserted(promos.size() - 1);
                break;
            case "sections":
                try { o.put("cards", new JSONArray()); } catch (JSONException ignored) { }
                sections.add(o);
                sectionAdapter.notifyItemInserted(sections.size() - 1);
                break;
            default:
                banners.add(o);
                bannerAdapter.notifyItemInserted(banners.size() - 1);
        }
    }

    private void save() {
        String type = currentTab();
        List<JSONObject> data = "promos".equals(type) ? promos : "sections".equals(type) ? sections : banners;

        progress.setVisibility(View.VISIBLE);
        JSONObject body = ApiClient.body("type", type);
        try { body.put("items", new JSONArray(data)); } catch (JSONException ignored) { }

        ApiClient.post(this, "staff_home_save.php", body, new ApiClient.Callback() {
            @Override public void onSuccess(JSONObject r) {
                if (isFinishing()) return;
                progress.setVisibility(View.GONE);
                Ui.toast(HomeContentActivity.this, "Saved. The app picks it up within a minute.");
            }

            @Override public void onError(String message, int statusCode) {
                if (isFinishing()) return;
                progress.setVisibility(View.GONE);
                if (statusCode != 401) Ui.toast(HomeContentActivity.this, message);
            }
        });
    }

    // ------------------------------------------------------------ shared helpers

    private static void bindText(EditText et, JSONObject obj, String key) {
        et.setText(obj.optString(key, ""));
        et.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) {
                try { obj.put(key, s.toString()); } catch (JSONException ignored) { }
            }
        });
    }

    private static void bindActive(SwitchMaterial sw, JSONObject obj) {
        sw.setOnCheckedChangeListener(null);
        sw.setChecked(obj.optBoolean("active", true));
        sw.setOnCheckedChangeListener((btn, checked) -> {
            try { obj.put("active", checked); } catch (JSONException ignored) { }
        });
    }

    // ------------------------------------------------------------ Banners

    private class BannerAdapter extends RecyclerView.Adapter<BannerAdapter.VH> {
        class VH extends RecyclerView.ViewHolder {
            SwitchMaterial swActive; TextView btnRemove;
            EditText etLine1, etLine2, etTag, etTarget, etBg, etAccent, etStarts, etEnds;
            VH(View v) {
                super(v);
                swActive = v.findViewById(R.id.swActive);
                btnRemove = v.findViewById(R.id.btnRemove);
                etLine1 = v.findViewById(R.id.etLine1);
                etLine2 = v.findViewById(R.id.etLine2);
                etTag = v.findViewById(R.id.etTag);
                etTarget = v.findViewById(R.id.etTarget);
                etBg = v.findViewById(R.id.etBg);
                etAccent = v.findViewById(R.id.etAccent);
                etStarts = v.findViewById(R.id.etStarts);
                etEnds = v.findViewById(R.id.etEnds);
            }
        }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_edit_banner, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            JSONObject o = banners.get(position);
            bindActive(h.swActive, o);
            bindText(h.etLine1, o, "line1");
            bindText(h.etLine2, o, "line2");
            bindText(h.etTag, o, "tag");
            bindText(h.etTarget, o, "target");
            bindText(h.etBg, o, "bg_color");
            bindText(h.etAccent, o, "accent_color");
            bindText(h.etStarts, o, "starts_at");
            bindText(h.etEnds, o, "ends_at");
            h.btnRemove.setOnClickListener(v -> {
                int pos = h.getBindingAdapterPosition();
                if (pos < 0) return;
                banners.remove(pos);
                notifyItemRemoved(pos);
            });
        }

        @Override public int getItemCount() { return banners.size(); }
    }

    // ------------------------------------------------------------ Promos

    private class PromoAdapter extends RecyclerView.Adapter<PromoAdapter.VH> {
        class VH extends RecyclerView.ViewHolder {
            SwitchMaterial swActive; TextView btnRemove;
            EditText etTitle, etSubtitle, etOldPrice, etPrice, etRibbon, etPromoPct, etTarget, etPreset, etTerms, etStarts, etEnds;
            VH(View v) {
                super(v);
                swActive = v.findViewById(R.id.swActive);
                btnRemove = v.findViewById(R.id.btnRemove);
                etTitle = v.findViewById(R.id.etTitle);
                etSubtitle = v.findViewById(R.id.etSubtitle);
                etOldPrice = v.findViewById(R.id.etOldPrice);
                etPrice = v.findViewById(R.id.etPrice);
                etRibbon = v.findViewById(R.id.etRibbon);
                etPromoPct = v.findViewById(R.id.etPromoPct);
                etTarget = v.findViewById(R.id.etTarget);
                etPreset = v.findViewById(R.id.etPreset);
                etTerms = v.findViewById(R.id.etTerms);
                etStarts = v.findViewById(R.id.etStarts);
                etEnds = v.findViewById(R.id.etEnds);
            }
        }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_edit_promo, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            JSONObject o = promos.get(position);
            bindActive(h.swActive, o);
            bindText(h.etTitle, o, "title");
            bindText(h.etSubtitle, o, "subtitle");
            bindText(h.etOldPrice, o, "old_price");
            bindText(h.etPrice, o, "price");
            bindText(h.etRibbon, o, "ribbon");
            bindText(h.etPromoPct, o, "promo_pct");
            bindText(h.etTarget, o, "target");
            bindText(h.etPreset, o, "preset");
            bindText(h.etTerms, o, "terms");
            bindText(h.etStarts, o, "starts_at");
            bindText(h.etEnds, o, "ends_at");
            h.btnRemove.setOnClickListener(v -> {
                int pos = h.getBindingAdapterPosition();
                if (pos < 0) return;
                promos.remove(pos);
                notifyItemRemoved(pos);
            });
        }

        @Override public int getItemCount() { return promos.size(); }
    }

    // ------------------------------------------------------------ Sections (with nested cards)

    private class SectionAdapter extends RecyclerView.Adapter<SectionAdapter.VH> {
        class VH extends RecyclerView.ViewHolder {
            SwitchMaterial swActive; TextView btnRemove, btnAddCard;
            EditText etTitle, etSeeAll;
            LinearLayout cardsBox;
            VH(View v) {
                super(v);
                swActive = v.findViewById(R.id.swActive);
                btnRemove = v.findViewById(R.id.btnRemove);
                btnAddCard = v.findViewById(R.id.btnAddCard);
                etTitle = v.findViewById(R.id.etTitle);
                etSeeAll = v.findViewById(R.id.etSeeAll);
                cardsBox = v.findViewById(R.id.cardsBox);
            }
        }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_edit_section, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            JSONObject section = sections.get(position);
            bindActive(h.swActive, section);
            bindText(h.etTitle, section, "title");
            bindText(h.etSeeAll, section, "see_all_target");

            h.cardsBox.removeAllViews();
            JSONArray cards = section.optJSONArray("cards");
            if (cards == null) {
                cards = new JSONArray();
                try { section.put("cards", cards); } catch (JSONException ignored) { }
            }
            final JSONArray finalCards = cards;
            for (int i = 0; i < finalCards.length(); i++) {
                JSONObject card = finalCards.optJSONObject(i);
                if (card != null) addCardRow(h, finalCards, card);
            }

            h.btnAddCard.setOnClickListener(v -> {
                JSONObject card = new JSONObject();
                try { card.put("active", true); } catch (JSONException ignored) { }
                finalCards.put(card);
                addCardRow(h, finalCards, card);
            });

            h.btnRemove.setOnClickListener(v -> {
                int pos = h.getBindingAdapterPosition();
                if (pos < 0) return;
                sections.remove(pos);
                notifyItemRemoved(pos);
            });
        }

        private void addCardRow(VH h, JSONArray cards, JSONObject card) {
            View row = LayoutInflater.from(h.itemView.getContext())
                    .inflate(R.layout.item_edit_card, h.cardsBox, false);
            bindText(row.findViewById(R.id.etLabel), card, "label");
            bindText(row.findViewById(R.id.etBadge), card, "badge");
            bindText(row.findViewById(R.id.etTarget), card, "target");
            row.findViewById(R.id.btnRemoveCard).setOnClickListener(v -> {
                removeFromArray(cards, card);
                h.cardsBox.removeView(row);
            });
            h.cardsBox.addView(row);
        }

        /** org.json has no remove-by-value, so rebuild the array without this one object */
        private void removeFromArray(JSONArray arr, JSONObject target) {
            List<Object> kept = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o != target) kept.add(o);
            }
            while (arr.length() > 0) arr.remove(arr.length() - 1);
            for (Object o : kept) arr.put(o);
        }

        @Override public int getItemCount() { return sections.size(); }
    }
}
