package com.example.mymy;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.TimeZone;

public class HelpFragment extends Fragment {

    // TODO: put your real support details here
    private static final String SUPPORT_PHONE = "+8801700000000";   // used by Call
    private static final String WHATSAPP_NUMBER = "8801700000000";  // digits only, no +
    private static final String MESSENGER_PAGE = "your.page.name";  // facebook.com/<this>
    private static final int OPEN_HOUR = 8;     // 8 AM
    private static final int CLOSE_HOUR = 22;   // 10 PM

    private static class Faq {
        final String question, answer;
        Faq(String q, String a) { question = q; answer = a; }
    }

    private final List<Faq> faqs = new ArrayList<>();
    private LinearLayout faqContainer;
    private TextView tvFaqEmpty, tvStatus;
    private View statusDot;

    public HelpFragment() {
        super(R.layout.fragment_help);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        statusDot = view.findViewById(R.id.statusDot);
        tvStatus = view.findViewById(R.id.tvStatus);
        faqContainer = view.findViewById(R.id.faqContainer);
        tvFaqEmpty = view.findViewById(R.id.tvFaqEmpty);

        view.findViewById(R.id.btnCall).setOnClickListener(v -> callSupport());
        view.findViewById(R.id.btnWhatsApp).setOnClickListener(v -> openWhatsApp());
        view.findViewById(R.id.btnMessenger).setOnClickListener(v -> openMessenger());
        view.findViewById(R.id.btnReport).setOnClickListener(v -> showReportSheet());

        buildFaqList();
        showFaqs("");

        ((EditText) view.findViewById(R.id.etSearchFaq)).addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { showFaqs(s.toString()); }
        });

        buildTrustSection((LinearLayout) view.findViewById(R.id.trustContainer));
    }

    @Override
    public void onResume() {
        super.onResume();
        updateStatus();
    }

    // ------------------------------------------------------------ support status

    private void updateStatus() {
        Calendar now = Calendar.getInstance(TimeZone.getTimeZone("Asia/Dhaka"));
        int hour = now.get(Calendar.HOUR_OF_DAY);
        boolean online = hour >= OPEN_HOUR && hour < CLOSE_HOUR;

        GradientDrawable dot = new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setColor(Color.parseColor(online ? "#7CFC9A" : "#FFB74D"));
        statusDot.setBackground(dot);

        tvStatus.setText(online
                ? "Support is online now  •  " + hourLabel(OPEN_HOUR) + " – " + hourLabel(CLOSE_HOUR)
                : "Offline now  •  back at " + hourLabel(OPEN_HOUR));
    }

    private String hourLabel(int hour24) {
        int h = hour24 % 12 == 0 ? 12 : hour24 % 12;
        return h + (hour24 < 12 ? " AM" : " PM");
    }

    // ------------------------------------------------------------ contact

    private void callSupport() {
        startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + SUPPORT_PHONE)));
    }

    private void openWhatsApp() {
        String url = "https://wa.me/" + WHATSAPP_NUMBER
                + "?text=" + Uri.encode("Hello, I need help with my booking.");
        openLink(url);
    }

    private void openMessenger() {
        openLink("https://m.me/" + MESSENGER_PAGE);
    }

    private void openLink(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(requireContext(), "No app found to open this link",
                    Toast.LENGTH_SHORT).show();
        }
    }

    // ------------------------------------------------------------ FAQ

    /** Sample answers: replace with your real policies */
    private void buildFaqList() {
        faqs.clear();
        faqs.add(new Faq("How do I book a service?",
                "Pick a service on Home, choose a package, select the date, time and address, then confirm. "
                        + "You can follow your booking in the Bookings tab."));
        faqs.add(new Faq("How can I pay?",
                "You can pay cash after the service is done, or use bKash, Nagad or a card. "
                        + "Your booking card shows whether the payment is Paid or Due."));
        faqs.add(new Faq("Can I cancel or reschedule a booking?",
                "Yes. Open the Bookings tab, find the upcoming booking and tap Cancel or Reschedule. "
                        + "Please do this before the worker is on the way."));
        faqs.add(new Faq("How are workers verified?",
                "Every worker is ID-verified and checked before joining. "
                        + "Once a worker is assigned, you can see their name on your booking."));
        faqs.add(new Faq("Are there any extra charges?",
                "The price shown when you book is what you pay. If extra parts or materials are needed, "
                        + "the worker tells you the cost first and starts only after you agree."));
        faqs.add(new Faq("What if I am not happy with the service?",
                "Tap Report a problem on this page, choose the booking and describe what happened. "
                        + "Our team will review it and contact you."));
        faqs.add(new Faq("How do refunds work?",
                "If you paid online and your booking is cancelled or the issue is approved, the amount "
                        + "is returned to your original payment method or your wallet."));
        faqs.add(new Faq("How do I use a gift card or voucher?",
                "Tap the Credit box on the Home screen to open your Wallet, choose Redeem, and enter "
                        + "your gift card number. Active vouchers can be used when you book."));
        faqs.add(new Faq("Which areas do you serve?",
                "We are growing area by area. Add your address when you book and the app will tell you "
                        + "if we serve your location."));
    }

    private void showFaqs(String rawQuery) {
        String query = rawQuery.toLowerCase(Locale.ROOT).trim();
        faqContainer.removeAllViews();

        List<Faq> matches = new ArrayList<>();
        for (Faq f : faqs) {
            if (query.isEmpty()
                    || f.question.toLowerCase(Locale.ROOT).contains(query)
                    || f.answer.toLowerCase(Locale.ROOT).contains(query)) {
                matches.add(f);
            }
        }

        faqContainer.setVisibility(matches.isEmpty() ? View.GONE : View.VISIBLE);
        tvFaqEmpty.setVisibility(matches.isEmpty() ? View.VISIBLE : View.GONE);

        for (int i = 0; i < matches.size(); i++) {
            Faq f = matches.get(i);
            View row = LayoutInflater.from(requireContext())
                    .inflate(R.layout.item_faq, faqContainer, false);

            TextView tvQ = row.findViewById(R.id.tvQuestion);
            TextView tvA = row.findViewById(R.id.tvAnswer);
            ImageView chevron = row.findViewById(R.id.ivChevron);

            tvQ.setText(f.question);
            tvA.setText(f.answer);
            if (i == matches.size() - 1) row.findViewById(R.id.faqDivider).setVisibility(View.GONE);

            row.findViewById(R.id.faqHeader).setOnClickListener(v -> {
                boolean open = tvA.getVisibility() == View.VISIBLE;
                tvA.setVisibility(open ? View.GONE : View.VISIBLE);
                chevron.animate().rotation(open ? 0f : 180f).setDuration(150).start();
            });
            faqContainer.addView(row);
        }
    }

    // ------------------------------------------------------------ trust

    private void buildTrustSection(LinearLayout container) {
        int[] icons = {R.drawable.ic_verified_user, R.drawable.ic_check_circle,
                R.drawable.ic_price_tag, R.drawable.ic_lock};
        String[] titles = {"Verified workers", "Service guarantee",
                "Clear pricing", "Safe payments"};
        String[] subtitles = {
                "Every worker is ID-checked before joining.",
                "Not satisfied? Report it and we will make it right.",
                "See the price before you book, no hidden charges.",
                "Pay cash after service or use bKash, Nagad and cards."};

        for (int i = 0; i < titles.length; i++) {
            View row = LayoutInflater.from(requireContext())
                    .inflate(R.layout.item_help_trust, container, false);
            ((ImageView) row.findViewById(R.id.ivTrustIcon)).setImageResource(icons[i]);
            ((TextView) row.findViewById(R.id.tvTrustTitle)).setText(titles[i]);
            ((TextView) row.findViewById(R.id.tvTrustSubtitle)).setText(subtitles[i]);
            container.addView(row);
        }
    }

    // ------------------------------------------------------------ report a problem

    private void showReportSheet() {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        View sheet = LayoutInflater.from(requireContext())
                .inflate(R.layout.bottom_sheet_report, null);
        dialog.setContentView(sheet);

        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        dialog.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        dialog.getBehavior().setSkipCollapsed(true);

        sheet.findViewById(R.id.btnClose).setOnClickListener(v -> dialog.dismiss());

        // Bookings the customer can report about
        List<String> bookingLabels = new ArrayList<>();
        bookingLabels.add("Not about a specific booking");
        List<Booking> reportable = new ArrayList<>();
        reportable.addAll(BookingRepository.get().getByStatus(Booking.Status.UPCOMING));
        reportable.addAll(BookingRepository.get().getByStatus(Booking.Status.COMPLETED));
        for (Booking b : reportable) {
            bookingLabels.add(b.service + "  •  " + b.id);
        }

        String[] issues = {
                "Worker was late or did not come",
                "Poor service quality",
                "Wrong charge or payment issue",
                "Worker behaviour",
                "Damage or missing item",
                "Other"
        };

        Spinner spBooking = sheet.findViewById(R.id.spBooking);
        Spinner spIssue = sheet.findViewById(R.id.spIssue);
        spBooking.setAdapter(spinnerAdapter(bookingLabels.toArray(new String[0])));
        spIssue.setAdapter(spinnerAdapter(issues));

        EditText etDescription = sheet.findViewById(R.id.etDescription);

        sheet.findViewById(R.id.btnSubmitReport).setOnClickListener(v -> {
            String description = etDescription.getText().toString().trim();
            if (description.length() < 10) {
                etDescription.setError("Please describe the problem (at least 10 characters)");
                etDescription.requestFocus();
                return;
            }

            int bookingIndex = spBooking.getSelectedItemPosition();
            String about = bookingIndex == 0 ? "your account" : reportable.get(bookingIndex - 1).id;
            String ticket = "#TK" + (1000 + new Random().nextInt(9000));

            // TODO: send ticket, booking, issue type and description to your backend
            NotificationStore.get().add(AppNotification.Type.SYSTEM,
                    "Report received " + ticket,
                    "We got your report about " + about + ". Our team will contact you soon.");

            Toast.makeText(requireContext(), "Report submitted " + ticket,
                    Toast.LENGTH_LONG).show();
            dialog.dismiss();
        });

        dialog.show();
    }

    private ArrayAdapter<String> spinnerAdapter(String[] items) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_item, items);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        return adapter;
    }
}