package com.example.mymy;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.NumberFormat;
import java.util.Locale;

public class OutstandingPaymentActivity extends AppCompatActivity {

    private final NumberFormat money = NumberFormat.getInstance(Locale.US);
    private LinearLayout container;
    private TextView tvTotal, tvEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_outstanding_payment);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        container = findViewById(R.id.listContainer);
        tvTotal = findViewById(R.id.tvTotal);
        tvEmpty = findViewById(R.id.tvEmpty);
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();            // reload when coming back from the payment screen
    }

    private void load() {
        ApiClient.post(this, "payments_due.php", ApiClient.body(), new ApiClient.Callback() {
            @Override
            public void onSuccess(JSONObject response) {
                if (isFinishing()) return;
                container.removeAllViews();
                long total = 0;
                int count = 0;

                JSONArray arr = response.optJSONArray("items");
                for (int i = 0; arr != null && i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o == null) continue;

                    final int bookingId = o.optInt("booking_id");
                    int amount = o.optInt("amount");
                    String method = o.optString("method");
                    String state = o.optString("state");

                    View row = LayoutInflater.from(OutstandingPaymentActivity.this)
                            .inflate(R.layout.item_outstanding, container, false);
                    ((TextView) row.findViewById(R.id.tvService)).setText(o.optString("service"));
                    ((TextView) row.findViewById(R.id.tvCode)).setText(o.optString("code") + "  •  " + method);
                    ((TextView) row.findViewById(R.id.tvAmount)).setText("৳" + money.format(amount));

                    TextView tvState = row.findViewById(R.id.tvState);
                    TextView btnPay = row.findViewById(R.id.btnPay);

                    if ("Cash".equals(method)) {
                        tvState.setText("Pay the worker directly");
                        tvState.setTextColor(Color.parseColor("#64748B"));
                        btnPay.setVisibility(View.GONE);
                    } else if ("pending".equals(state)) {
                        tvState.setText("We are verifying your payment");
                        tvState.setTextColor(Color.parseColor("#4338CA"));
                        btnPay.setVisibility(View.GONE);
                    } else if ("rejected".equals(state)) {
                        tvState.setText("Not accepted: " + o.optString("reject_reason"));
                        tvState.setTextColor(Color.parseColor("#B91C1C"));
                        btnPay.setText("Pay again");
                    } else {
                        tvState.setText("Waiting for your payment");
                        tvState.setTextColor(Color.parseColor("#B45309"));
                        btnPay.setText("Pay now");
                    }

                    btnPay.setOnClickListener(v -> {
                        Intent intent = new Intent(OutstandingPaymentActivity.this,
                                PaymentInstructionsActivity.class);
                        intent.putExtra(PaymentInstructionsActivity.EXTRA_BOOKING_ID, bookingId);
                        startActivity(intent);
                    });

                    container.addView(row);
                    total += amount;
                    count++;
                }

                tvTotal.setText("৳" + money.format(total));
                tvEmpty.setVisibility(count == 0 ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(String message, int statusCode) {
                if (isFinishing()) return;
                Toast.makeText(OutstandingPaymentActivity.this, message, Toast.LENGTH_SHORT).show();
                tvEmpty.setVisibility(View.VISIBLE);
            }
        });
    }
}