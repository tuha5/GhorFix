package com.example.mymy;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

public class OffersFragment extends Fragment {

    public OffersFragment() {
        super(R.layout.fragment_offers);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        RecyclerView rv = view.findViewById(R.id.rvOffers);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(new PromoAdapter(HomeContent.promos(), true,
                p -> ServiceRouter.open(requireContext(), p.target, p.preset, p.promoPct)));
    }
}