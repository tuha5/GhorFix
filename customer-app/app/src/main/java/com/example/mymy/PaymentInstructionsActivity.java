package com.example.mymy;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

import java.text.NumberFormat;
import java.util.Locale;

public class PaymentInstructionsActivity extends AppCompatActivity {

    public static final String EXTRA_BOOKING_ID = "booking_id";

    private final NumberFormat money = NumberFormat.getInstance(Locale.US);
    private int bookingId;
    private String account = "", reference = "";
    private int amount;

    private TextView tvIntro, tvAccount, tvAccountType, tvAmount, tvReference, tvReward, tvState, btnSubmit;
    private EditText etTxn, etSender;
    private View contentBox, formBox;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_payment_instructions);

        bookingId = getIntent().getIntExtra(EXTRA_BOOKING_ID, 0);

        tvIntro = findViewById(R.id.tvIntro);
        tvAccount = findViewById(R.id.tvAccount);
        tvAccountType = findViewById(R.id.tvAccountType);
        tvAmount = findViewById(R.id.tvAmount);
        tvReference = findViewById(R.id.tvReference);
        tvReward = findViewById(R.id.tvReward);
        tvState = findViewById(R.id.tvState);
        etTxn = findViewById(R.id.etTxn);
        etSender = findViewById(R.id.etSender);
        btnSubmit = findViewById(R.id.btnSubmit);
        contentBox = findViewById(R.id.contentBox);
        formBox = findViewById(R.id.formBox);

        findViewById(R.id.btnBack).setOnClickListener(v -> goToBookings());
        findViewById(R.id.tvLater).setOnClickListener(v -> goToBookings());
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() { goToBookings(); }
        });

        findViewById(R.id.btnCopyAccount).setOnClickListener(v -> copy("Number", account));
        findViewById(R.id.btnCopyAmount).setOnClickListener(v -> copy("Amount", String.valueOf(amount)));
        findViewById(R.id.btnCopyRef).setOnClickListener(v -> copy("Reference", reference));
        btnSubmit.setOnClickListener(v -> submit());

        load();
    }

    private void goToBookings() {
        Intent i = new Intent(this, MainActivity.class);
        i.putExtra("OPEN_TAB", 1);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(i);
        finish();
    }

    private void copy(String label, String text) {
        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        cm.setPrimaryClip(ClipData.newPlainText(label, text));
        Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show();
    }

    private void showState(String text, String color) {
        tvState.setText(text);
        tvState.setTextColor(Color.parseColor(color));
        tvState.setVisibility(View.VISIBLE);
    }

    private void load() {
        ApiClient.post(this, "payment_instructions.php", ApiClient.body("booking_id", bookingId),
                new ApiClient.Callback() {
                    @Override
                    public void onSuccess(JSONObject r) {
                        if (isFinishing()) return;
                        String title = r.optString("title");
                        String type = r.optString("account_type");
                        account = r.optString("account");
                        reference = r.optString("reference");
                        amount = r.optInt("amount");

                        ((TextView) findViewById(R.id.tvTitle)).setText("Pay with " + title);
                        tvIntro.setText("1. Open your " + title + " app and choose Send Money.\n"
                                + "2. Send exactly the amount below to our number.\n"
                                + "3. If the app asks for a reference, enter " + reference + ".\n"
                                + "4. Copy the Transaction ID from your confirmation and enter it below.");
                        tvAccount.setText(account);
                        tvAccountType.setText(type.isEmpty() ? "" : type + " account");
                        tvAmount.setText("৳" + money.format(amount));
                        tvReference.setText(reference);

                        int reward = r.optInt("reward");
                        if (reward > 0) {
                            tvReward.setText("Pay now and get ৳" + reward
                                    + " back as wallet credit once your service is completed.");
                            tvReward.setVisibility(View.VISIBLE);
                        }

                        String state = r.optString("state");
                        if ("pending".equals(state)) {
                            formBox.setVisibility(View.GONE);
                            showState("We are verifying your payment. This usually takes a short while.", "#4338CA");
                        } else if ("rejected".equals(state)) {
                            showState("Your last payment was not accepted: " + r.optString("reject_reason")
                                    + "\nPlease check the details and enter the transaction ID again.", "#B91C1C");
                        }
                        contentBox.setVisibility(View.VISIBLE);
                    }

                    @Override
                    public void onError(String message, int statusCode) {
                        if (isFinishing()) return;
                        showState(message, "#B91C1C");
                    }
                });
    }

    private void submit() {
        String txn = etTxn.getText().toString().trim().toUpperCase(Locale.ROOT);
        String sender = etSender.getText().toString().replaceAll("[\\s-]", "");

        if (!txn.matches("[A-Z0-9]{8,12}")) {
            etTxn.setError("Enter the transaction ID from your payment message");
            return;
        }
        if (!sender.matches("^(\\+?88)?01[3-9]\\d{8}$")) {
            etSender.setError("Enter the phone number you paid from");
            return;
        }

        btnSubmit.setEnabled(false);
        btnSubmit.setAlpha(0.6f);
        btnSubmit.setText("Submitting...");

        ApiClient.post(this, "payment_submit.php",
                ApiClient.body("booking_id", bookingId, "txn_id", txn, "sender_phone", sender),
                new ApiClient.Callback() {
                    @Override
                    public void onSuccess(JSONObject r) {
                        if (isFinishing()) return;
                        new AlertDialog.Builder(PaymentInstructionsActivity.this)
                                .setTitle("Payment submitted")
                                .setMessage("Thank you! We will verify your payment shortly. "
                                        + "You can follow it in your bookings.")
                                .setCancelable(false)
                                .setPositiveButton("View bookings", (d, w) -> goToBookings())
                                .show();
                    }

                    @Override
                    public void onError(String message, int statusCode) {
                        if (isFinishing()) return;
                        btnSubmit.setEnabled(true);
                        btnSubmit.setAlpha(1f);
                        btnSubmit.setText("Submit payment");
                        if (statusCode == 409) etTxn.setError(message);   // ID already used
                        else Toast.makeText(PaymentInstructionsActivity.this, message, Toast.LENGTH_LONG).show();
                    }
                });
    }
}