package com.example.mymy;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class PaymentMethodsActivity extends AppCompatActivity {

    public static final String PREFS = "pay_prefs";
    public static final String KEY_DEFAULT = "default";   // index into CheckoutActivity.PAY_TITLES
    public static final String KEY_BKASH = "bkash";
    public static final String KEY_NAGAD = "nagad";

    private static final String[] TITLES = {"Cash after service", "bKash", "Nagad", "Card"};
    private static final String[] SUBS = {
            "Pay the professional when the job is done",
            "Pay with your bKash wallet",
            "Pay with your Nagad wallet",
            "Debit / credit card via secure gateway"};

    private int selected;
    private final View[] rows = new View[4];
    private EditText etBkash, etNagad;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_payment_methods);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        selected = prefs.getInt(KEY_DEFAULT, 0);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        etBkash = findViewById(R.id.etBkash);
        etNagad = findViewById(R.id.etNagad);
        etBkash.setText(prefs.getString(KEY_BKASH, ""));
        etNagad.setText(prefs.getString(KEY_NAGAD, ""));

        LinearLayout list = findViewById(R.id.optionList);
        for (int i = 0; i < TITLES.length; i++) {
            final int idx = i;
            View row = LayoutInflater.from(this).inflate(R.layout.item_pay_option, list, false);
            ((TextView) row.findViewById(R.id.tvTitle)).setText(TITLES[i]);
            ((TextView) row.findViewById(R.id.tvSub)).setText(SUBS[i]);
            row.setOnClickListener(v -> { selected = idx; paint(); });
            rows[i] = row;
            list.addView(row);
        }
        paint();

        findViewById(R.id.btnSave).setOnClickListener(v -> save());
    }

    private void paint() {
        for (int i = 0; i < rows.length; i++) {
            ImageView check = rows[i].findViewById(R.id.ivCheck);
            check.setVisibility(i == selected ? View.VISIBLE : View.INVISIBLE);
        }
    }

    private void save() {
        String bk = etBkash.getText().toString().trim();
        String ng = etNagad.getText().toString().trim();
        if (!bk.isEmpty() && !bk.matches("^(\\+?88)?01[3-9]\\d{8}$")) {
            etBkash.setError("Enter a valid BD number");
            return;
        }
        if (!ng.isEmpty() && !ng.matches("^(\\+?88)?01[3-9]\\d{8}$")) {
            etNagad.setError("Enter a valid BD number");
            return;
        }
        // Only wallet phone numbers are stored. Never store card numbers.
        prefs.edit().putInt(KEY_DEFAULT, selected)
                .putString(KEY_BKASH, bk).putString(KEY_NAGAD, ng).apply();
        Toast.makeText(this, "Payment preference saved", Toast.LENGTH_SHORT).show();
        finish();
    }
}