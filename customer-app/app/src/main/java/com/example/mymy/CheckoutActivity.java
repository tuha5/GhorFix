package com.example.mymy;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class CheckoutActivity extends AppCompatActivity {

    public static final String EXTRA_NAME = "name";
    public static final String EXTRA_DETAILS = "details";
    public static final String EXTRA_TOTAL = "total";
    public static final String EXTRA_SELECTED = "selected";
    public static final String EXTRA_BASE = "base";
    private static final int[] SLOT_HOURS = {9, 11, 13, 15, 17, 19};
    private static final String[] SLOT_LABELS =
            {"9:00 AM", "11:00 AM", "1:00 PM", "3:00 PM", "5:00 PM", "7:00 PM"};
    // Order used by Profile > Payment methods when it saves the default (an index)
    private static final String[] PAY_CODES = {"cash", "bkash", "nagad", "card"};
    private final Calendar[] days = new Calendar[7];
    private final NumberFormat money = NumberFormat.getInstance(Locale.US);
    private int selectedDate = 0, selectedSlot = -1;
    private String name, details;
    private int total;
    private int[] selected = new int[0];
    private int base;
    private List<PayMethod> methods = PayMethod.offline("Loading...");
    private String wantedPay = "cash";    // what the user chose (or their saved default)
    private LinearLayout dateBox, slotBox, payBox;
    private EditText etAddress, etNote;
    private TextView btnConfirm;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_checkout);
        getWindow().setStatusBarColor(Color.parseColor("#312E81"));

        name = getIntent().getStringExtra(EXTRA_NAME);
        details = getIntent().getStringExtra(EXTRA_DETAILS);
        total = getIntent().getIntExtra(EXTRA_TOTAL, 0);
        selected = getIntent().getIntArrayExtra(EXTRA_SELECTED);
        if (selected == null) selected = new int[0];
        base = getIntent().getIntExtra(EXTRA_BASE, 0);

        ((TextView) findViewById(R.id.tvSummaryService)).setText(name);
        ((TextView) findViewById(R.id.tvSummaryDetails)).setText(details);
        ((TextView) findViewById(R.id.tvTotal)).setText("৳" + money.format(total));

        dateBox = findViewById(R.id.dateContainer);
        slotBox = findViewById(R.id.slotContainer);
        payBox = findViewById(R.id.payContainer);
        etAddress = findViewById(R.id.etAddress);
        etNote = findViewById(R.id.etNote);
        btnConfirm = findViewById(R.id.btnConfirm);

        // Pre-fill the address the user chose on Home (or the one saved in Edit Profile)
        String chosen = SelectAddressActivity.getCurrent(this);
        etAddress.setText(!chosen.isEmpty() ? chosen
                : getSharedPreferences(EditProfileActivity.PREFS, MODE_PRIVATE)
                  .getString(EditProfileActivity.KEY_ADDRESS, ""));

        Calendar now = Calendar.getInstance();
        for (int i = 0; i < days.length; i++) {
            Calendar d = (Calendar) now.clone();
            d.add(Calendar.DAY_OF_YEAR, i);
            days[i] = d;
        }

        // Start on the first day that still has a free time slot
        for (int i = 0; i < days.length; i++) {
            if (anySlotAvailable(i)) { selectedDate = i; break; }
        }

        // Start with the default chosen in Profile > Payment methods (read once; taps change it afterward)
        int savedDefault = getSharedPreferences(PaymentMethodsActivity.PREFS, MODE_PRIVATE)
                .getInt(PaymentMethodsActivity.KEY_DEFAULT, 0);
        if (savedDefault >= 0 && savedDefault < PAY_CODES.length) wantedPay = PAY_CODES[savedDefault];

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        btnConfirm.setOnClickListener(v -> confirm());

        renderDates();
        renderSlots();
        renderPayments();
        loadRealPrice();
    }

    private JSONArray selectedJson() {
        JSONArray arr = new JSONArray();
        for (int s : selected) arr.put(s);
        return arr;
    }

    private JSONObject selectionBody() {
        JSONObject o = ApiClient.body("service", name, "base", base);
        try { o.put("selected", selectedJson()); } catch (Exception ignored) { }
        return o;
    }

    private void loadRealPrice() {
        ApiClient.post(this, "service_price.php", selectionBody(), new ApiClient.Callback() {
            @Override public void onSuccess(JSONObject r) {
                if (isFinishing()) return;
                total = r.optInt("price", total);
                ((TextView) findViewById(R.id.tvTotal)).setText("৳" + money.format(total));
                loadPaymentMethods();
            }
            @Override public void onError(String message, int statusCode) {
                if (isFinishing()) return;
                loadPaymentMethods();   // keep the price we were given; still lets checkout proceed
            }
        });
    }

    // ------------------------------------------------------------ date and time

    private boolean isSlotAvailable(int dateIndex, int slotIndex) {
        if (dateIndex > 0) return true;
        Calendar now = Calendar.getInstance();
        int nowMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        return SLOT_HOURS[slotIndex] * 60 >= nowMinutes + 60;   // at least 1 hour from now
    }

    private boolean anySlotAvailable(int dateIndex) {
        for (int s = 0; s < SLOT_HOURS.length; s++) {
            if (isSlotAvailable(dateIndex, s)) return true;
        }
        return false;
    }

    private void renderDates() {
        dateBox.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        SimpleDateFormat dow = new SimpleDateFormat("EEE", Locale.ENGLISH);

        for (int i = 0; i < days.length; i++) {
            final int di = i;
            View chip = inflater.inflate(R.layout.item_date_chip, dateBox, false);
            TextView tvDow = chip.findViewById(R.id.tvDow);
            TextView tvDay = chip.findViewById(R.id.tvDay);
            tvDow.setText(i == 0 ? "Today" : dow.format(days[i].getTime()));
            tvDay.setText(String.valueOf(days[i].get(Calendar.DAY_OF_MONTH)));

            boolean sel = i == selectedDate;
            chip.setBackgroundResource(sel ? R.drawable.bg_card_choice_selected : R.drawable.bg_choice_square);
            tvDow.setTextColor(Color.parseColor(sel ? "#FFFFFF" : "#64748B"));
            tvDay.setTextColor(Color.parseColor(sel ? "#FFFFFF" : "#0F172A"));

            chip.setOnClickListener(v -> {
                selectedDate = di;
                if (selectedSlot >= 0 && !isSlotAvailable(selectedDate, selectedSlot)) selectedSlot = -1;
                renderDates();
                renderSlots();
            });
            dateBox.addView(chip);
        }
    }

    private void renderSlots() {
        slotBox.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);

        for (int i = 0; i < SLOT_HOURS.length; i++) {
            final int si = i;
            View chip = inflater.inflate(R.layout.item_choice_chip, slotBox, false);
            TextView label = chip.findViewById(R.id.tvChipLabel);
            label.setText(SLOT_LABELS[i]);

            boolean available = isSlotAvailable(selectedDate, i);
            boolean sel = i == selectedSlot;
            label.setBackgroundResource(sel ? R.drawable.bg_choice_selected : R.drawable.bg_choice);
            label.setTextColor(Color.parseColor(sel ? "#FFFFFF" : "#0F172A"));
            chip.setAlpha(available ? 1f : 0.35f);

            if (available) {
                label.setOnClickListener(v -> {
                    selectedSlot = si;
                    renderSlots();
                });
            } else {
                label.setOnClickListener(null);
                label.setClickable(false);
            }
            slotBox.addView(chip);
        }
    }

    // ------------------------------------------------------------ payment

    /** The option that is actually selected: the user's choice if it is available, otherwise Cash */
    private PayMethod currentMethod() {
        for (PayMethod m : methods) {
            if (m.code.equals(wantedPay) && m.enabled) return m;
        }
        for (PayMethod m : methods) {
            if (m.code.equals("cash")) return m;
        }
        return methods.get(0);
    }

    private void loadPaymentMethods() {
        ApiClient.post(this, "payment_methods.php", ApiClient.body("amount", total),
                new ApiClient.Callback() {
                    @Override
                    public void onSuccess(JSONObject r) {
                        if (isFinishing()) return;
                        JSONArray arr = r.optJSONArray("methods");
                        if (arr == null) return;
                        List<PayMethod> list = new ArrayList<>();
                        for (int i = 0; i < arr.length(); i++) {
                            JSONObject o = arr.optJSONObject(i);
                            if (o != null) list.add(PayMethod.fromJson(o));
                        }
                        if (list.isEmpty()) return;
                        methods = list;
                        renderPayments();
                    }

                    @Override
                    public void onError(String message, int statusCode) {
                        if (isFinishing()) return;
                        methods = PayMethod.offline("Unavailable right now");
                        renderPayments();
                    }
                });
    }

    private void renderPayments() {
        payBox.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        String selectedCode = currentMethod().code;

        for (PayMethod m : methods) {
            View card = inflater.inflate(R.layout.item_radio_card, payBox, false);
            ((TextView) card.findViewById(R.id.tvCardTitle)).setText(m.title);

            TextView note = card.findViewById(R.id.tvCardBullets);
            note.setText(m.note);
            note.setVisibility(View.VISIBLE);

            // "Get ৳50 back" chip on pay-now options
            TextView badge = card.findViewById(R.id.tvCardBadge);
            if (m.enabled && m.reward > 0) {
                badge.setText("Get ৳" + m.reward + " back");
                badge.setVisibility(View.VISIBLE);
            } else {
                badge.setVisibility(View.GONE);
            }

            boolean sel = m.code.equals(selectedCode);
            card.setBackgroundResource(sel ? R.drawable.bg_card_option_selected : R.drawable.bg_card_option);
            ((ImageView) card.findViewById(R.id.ivRadio))
                    .setImageResource(sel ? R.drawable.ic_radio_on : R.drawable.ic_radio_off);

            if (m.enabled) {
                makeCardTappable(card, v -> {
                    wantedPay = m.code;
                    renderPayments();
                });
            } else {
                card.setAlpha(0.5f);      // "coming soon": visible but not selectable
                card.setClickable(false);
            }
            payBox.addView(card);
        }
    }

    /** Makes the whole card respond to taps, even if inner views were marked clickable in the XML */
    static void makeCardTappable(View card, View.OnClickListener listener) {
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

    // ------------------------------------------------------------ confirm

    private void confirm() {
        String address = etAddress.getText().toString().trim();

        if (selectedSlot < 0) {
            Toast.makeText(this, "Please choose a time", Toast.LENGTH_SHORT).show();
            return;
        }
        if (address.length() < 5) {
            etAddress.setError("Enter your full address");
            etAddress.requestFocus();
            return;
        }

        Calendar when = (Calendar) days[selectedDate].clone();
        when.set(Calendar.HOUR_OF_DAY, SLOT_HOURS[selectedSlot]);
        when.set(Calendar.MINUTE, 0);
        when.set(Calendar.SECOND, 0);
        when.set(Calendar.MILLISECOND, 0);

        if (when.getTimeInMillis() <= System.currentTimeMillis()) {
            Toast.makeText(this, "That time has passed, please choose another",
                    Toast.LENGTH_SHORT).show();
            renderSlots();
            return;
        }

        btnConfirm.setEnabled(false);
        btnConfirm.setAlpha(0.6f);
        btnConfirm.setText("Please wait...");

        final PayMethod chosen = currentMethod();
        final String whenText = new SimpleDateFormat("EEE d MMM, h:mm a", Locale.ENGLISH).format(when.getTime());

        JSONObject body = ApiClient.body(
                "service", name,
                "details", details,
                "address", address,
                "note", etNote.getText().toString().trim(),
                "base", base,
                "payment_method", chosen.apiName(),
                "scheduled_ts", when.getTimeInMillis() / 1000L);
        try { body.put("selected", selectedJson()); } catch (Exception ignored) { }

        ApiClient.post(this, "bookings_create.php", body,
                new ApiClient.Callback() {
                    @Override
                    public void onSuccess(JSONObject response) {
                        Booking booking = Booking.fromJson(response.optJSONObject("booking"));
                        BookingRepository.get().add(booking);

                        if (chosen.manual) {
                            // bKash / Nagad: the booking exists, now the user sends the money
                            NotificationStore.get().add(AppNotification.Type.BOOKING, "Booking placed",
                                    name + " is booked for " + whenText + ". Send your " + chosen.title
                                            + " payment to complete it.");
                            Intent i = new Intent(CheckoutActivity.this, PaymentInstructionsActivity.class);
                            i.putExtra(PaymentInstructionsActivity.EXTRA_BOOKING_ID, booking.dbId);
                            startActivity(i);
                            finish();
                            return;
                        }

                        NotificationStore.get().add(AppNotification.Type.BOOKING, "Booking confirmed",
                                name + " is booked for " + whenText + ". A worker will be assigned soon.");

                        new AlertDialog.Builder(CheckoutActivity.this)
                                .setTitle("Booking confirmed")
                                .setMessage("Your booking id is " + booking.id + ".\nA worker will be assigned "
                                        + "soon and you will get a notification.")
                                .setCancelable(false)
                                .setPositiveButton("View bookings", (d, w) -> openMain(1))
                                .setNegativeButton("Back to home", (d, w) -> openMain(0))
                                .show();
                    }

                    @Override
                    public void onError(String message, int statusCode) {
                        btnConfirm.setEnabled(true);
                        btnConfirm.setAlpha(1f);
                        btnConfirm.setText("Confirm booking");
                        Toast.makeText(CheckoutActivity.this, message, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void openMain(int tab) {
        Intent i = new Intent(this, MainActivity.class);
        i.putExtra("OPEN_TAB", tab);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(i);
        finish();
    }
}
