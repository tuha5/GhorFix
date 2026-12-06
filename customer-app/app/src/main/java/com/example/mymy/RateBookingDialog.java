package com.example.mymy;

import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import org.json.JSONObject;

/**
 * Star-rating dialog, built in code (no layout file needed).
 * Use:  RateBookingDialog.show(context, booking.dbId, () -> reloadBookings());
 */
public final class RateBookingDialog {

    private RateBookingDialog() {}

    private static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    public static void show(Context ctx, int bookingDbId, Runnable onDone) {
        final int[] rating = {0};

        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(ctx, 24), dp(ctx, 16), dp(ctx, 24), dp(ctx, 4));

        TextView hint = new TextView(ctx);
        hint.setText("Tap a star to rate");
        hint.setTextColor(Color.parseColor("#64748B"));
        hint.setGravity(Gravity.CENTER);
        box.addView(hint);

        LinearLayout stars = new LinearLayout(ctx);
        stars.setGravity(Gravity.CENTER);
        final TextView[] star = new TextView[5];
        for (int i = 0; i < 5; i++) {
            final int value = i + 1;
            TextView s = new TextView(ctx);
            s.setText("★");
            s.setTextSize(36);
            s.setPadding(dp(ctx, 6), dp(ctx, 4), dp(ctx, 6), dp(ctx, 4));
            s.setTextColor(Color.parseColor("#CBD5E1"));
            s.setOnClickListener(v -> {
                rating[0] = value;
                for (int k = 0; k < 5; k++) {
                    star[k].setTextColor(Color.parseColor(k < value ? "#F59E0B" : "#CBD5E1"));
                }
            });
            star[i] = s;
            stars.addView(s);
        }
        box.addView(stars);

        final EditText comment = new EditText(ctx);
        comment.setHint("Tell us more (optional)");
        comment.setMaxLines(4);
        comment.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(255)});
        box.addView(comment, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        final AlertDialog dialog = new AlertDialog.Builder(ctx)
                .setTitle("How was the service?")
                .setView(box)
                .setPositiveButton("Submit", null)      // set below so the dialog stays open on errors
                .setNegativeButton("Later", null)
                .create();
        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener((View v) -> {
            if (rating[0] == 0) {
                Toast.makeText(ctx, "Please choose 1 to 5 stars", Toast.LENGTH_SHORT).show();
                return;
            }
            v.setEnabled(false);
            ApiClient.post(ctx, "booking_rate.php",
                    ApiClient.body("booking_id", bookingDbId, "rating", rating[0],
                            "comment", comment.getText().toString().trim()),
                    new ApiClient.Callback() {
                        @Override
                        public void onSuccess(JSONObject r) {
                            dialog.dismiss();
                            Toast.makeText(ctx, "Thank you for your feedback!", Toast.LENGTH_SHORT).show();
                            if (onDone != null) onDone.run();
                        }

                        @Override
                        public void onError(String message, int statusCode) {
                            v.setEnabled(true);
                            Toast.makeText(ctx, message, Toast.LENGTH_LONG).show();
                        }
                    });
        });
    }
}
