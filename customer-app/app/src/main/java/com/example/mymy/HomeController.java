package com.example.mymy;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.CompositePageTransformer;
import androidx.viewpager2.widget.MarginPageTransformer;
import androidx.viewpager2.widget.ViewPager2;

import java.util.List;

public class HomeController {

    private static final long SLIDE_INTERVAL = 4000;

    private final MainActivity act;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private ViewPager2 pager;
    private LinearLayout dots;
    private int bannerCount;
    private boolean running;
    private ViewPager2.OnPageChangeCallback pageCallback;

    private final Runnable slideNext = new Runnable() {
        @Override
        public void run() {
            if (!running || bannerCount < 2) return;
            pager.setCurrentItem((pager.getCurrentItem() + 1) % bannerCount, true);
            handler.postDelayed(this, SLIDE_INTERVAL);
        }
    };

    public HomeController(MainActivity act) {
        this.act = act;
    }

    public void setup() {
        setupBanners();
        btnallServices();
        setupPromos();
        setupSections();
    }

    /** Rebuilds banners, offers and sections after new content arrives from the server */
    public void refresh() {
        boolean wasRunning = running;
        stop();
        setupBanners();
        setupPromos();
        setupSections();
        if (wasRunning) start();
    }

    /** Start auto-sliding the banners (call when Home is visible) */
    public void start() {
        if (running || bannerCount < 2) return;
        running = true;
        handler.postDelayed(slideNext, SLIDE_INTERVAL);
    }

    /** Stop auto-sliding (call when Home is hidden) */
    public void stop() {
        running = false;
        handler.removeCallbacks(slideNext);
    }

    private int dp(int v) {
        return Math.round(v * act.getResources().getDisplayMetrics().density);
    }

    // ------------------------------------------------------------ banners

    private void setupBanners() {
        pager = act.findViewById(R.id.bannerPager);
        dots = act.findViewById(R.id.bannerDots);
        dots.removeAllViews();

        List<HomeContent.Banner> banners = HomeContent.banners();
        bannerCount = banners.size();

        pager.setAdapter(new BannerAdapter(banners, b -> act.openTarget(b.target)));
        pager.setOffscreenPageLimit(2);

        // Show a small peek of the next banner
        RecyclerView inner = (RecyclerView) pager.getChildAt(0);
        inner.setPadding(dp(12), 0, dp(28), 0);
        inner.setClipToPadding(false);
        CompositePageTransformer transformer = new CompositePageTransformer();
        transformer.addTransformer(new MarginPageTransformer(dp(8)));
        pager.setPageTransformer(transformer);

        for (int i = 0; i < bannerCount; i++) {
            View dot = new View(act);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(6), dp(6));
            lp.setMargins(dp(3), 0, dp(3), 0);
            dot.setLayoutParams(lp);
            dots.addView(dot);
        }
        updateDots(0);

        if (pageCallback != null) pager.unregisterOnPageChangeCallback(pageCallback);
        pageCallback = new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                updateDots(position);
            }

            @Override
            public void onPageScrollStateChanged(int state) {
                handler.removeCallbacks(slideNext);   // pause while the user drags
                if (state == ViewPager2.SCROLL_STATE_IDLE && running) {
                    handler.postDelayed(slideNext, SLIDE_INTERVAL);
                }
            }
        };
        pager.registerOnPageChangeCallback(pageCallback);
    }

    private void updateDots(int selected) {
        for (int i = 0; i < dots.getChildCount(); i++) {
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(Color.parseColor(i == selected ? "#4F46E5" : "#CBD5E1"));
            dots.getChildAt(i).setBackground(g);
        }
    }

    // ------------------------------------------------------------ All Services

    private void btnallServices() {
        View banner = act.findViewById(R.id.btnAllServices);
        banner.setOnClickListener(v -> act.startActivity(new Intent(act, AllServicesActivity.class)));
    }

    // ------------------------------------------------------------ buy more save more

    private void setupPromos() {
        RecyclerView rv = act.findViewById(R.id.promoList);
        rv.setLayoutManager(new LinearLayoutManager(act, LinearLayoutManager.HORIZONTAL, false));
        rv.setNestedScrollingEnabled(false);
        rv.setAdapter(new PromoAdapter(HomeContent.promos(), false,
                p -> ServiceRouter.open(act, p.target, p.preset, p.promoPct)));

        act.findViewById(R.id.btnViewAll).setOnClickListener(v -> act.showOffersTab());
    }

    // ------------------------------------------------------------ category sections

    private void setupSections() {
        LinearLayout container = act.findViewById(R.id.categorySections);
        LayoutInflater inflater = LayoutInflater.from(act);
        container.removeAllViews();

        for (HomeContent.Section section : HomeContent.sections()) {
            View block = inflater.inflate(R.layout.item_home_section, container, false);
            ((TextView) block.findViewById(R.id.tvSectionTitle)).setText(section.title);
            block.findViewById(R.id.tvSeeAll).setOnClickListener(v -> act.openTarget(section.seeAllTarget));

            // Section icon: uses ic_section_<title> if you added it, otherwise keeps the placeholder
            ImageHelper.load((ImageView) block.findViewById(R.id.ivSectionIcon),
                    ImageView.ScaleType.FIT_CENTER, "ic_section_", section.title);

            RecyclerView rv = block.findViewById(R.id.rvCards);
            rv.setLayoutManager(new LinearLayoutManager(act, LinearLayoutManager.HORIZONTAL, false));
            rv.setNestedScrollingEnabled(false);
            rv.setAdapter(new HomeCardAdapter(section.cards, c -> act.openTarget(c.target)));

            container.addView(block);
        }
    }
}