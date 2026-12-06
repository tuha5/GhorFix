package com.example.mymy;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import org.json.JSONObject;

public class ReferralActivity extends AppCompatActivity {

    private TextView tvCode, tvStats;
    private String code = null;
    private int bonus = 50;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_referral);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        tvCode = findViewById(R.id.tvCode);
        tvStats = findViewById(R.id.tvStats);
        tvCode.setText("······");

        findViewById(R.id.btnCopy).setOnClickListener(v -> {
            if (code == null) { notReady(); return; }
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("referral", code));
            Toast.makeText(this, "Code copied", Toast.LENGTH_SHORT).show();
        });

        findViewById(R.id.btnShare).setOnClickListener(v -> {
            if (code == null) { notReady(); return; }
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            // TODO: add your Play Store link at the end
            send.putExtra(Intent.EXTRA_TEXT,
                    "Book trusted home services in Bangladesh! Use my code " + code
                            + " and get ৳" + bonus + " on your first booking.");
            startActivity(Intent.createChooser(send, "Refer a friend"));
        });

        load();
    }

    private void notReady() {
        Toast.makeText(this, "Loading your code, please wait", Toast.LENGTH_SHORT).show();
    }

    private void load() {
        ApiClient.post(this, "referral_info.php", ApiClient.body(), new ApiClient.Callback() {
            @Override
            public void onSuccess(JSONObject r) {
                if (isFinishing()) return;
                code = r.optString("code", null);
                bonus = r.optInt("bonus", 50);
                tvCode.setText(code == null ? "······" : code);
                tvStats.setText("Friends joined: " + r.optInt("invited")
                        + "   •   Rewarded: " + r.optInt("rewarded")
                        + "   •   Earned: ৳" + r.optInt("earned"));
            }

            @Override
            public void onError(String message, int statusCode) {
                if (isFinishing()) return;
                tvCode.setText("······");
                tvStats.setText("Couldn't load your code. Check your connection and reopen this screen.");
            }
        });
    }
}