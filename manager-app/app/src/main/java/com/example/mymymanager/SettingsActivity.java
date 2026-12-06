package com.example.mymymanager;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import com.google.android.material.switchmaterial.SwitchMaterial;
import org.json.JSONArray;
import org.json.JSONObject;

/** Owner only: bKash/Nagad numbers and the pay-online reward rules. */
public class SettingsActivity extends BaseActivity {

    private SwitchMaterial swRewardEnabled, swFirstOnly, swBkash, swNagad;
    private EditText etPct, etCap, etMinOrder, etBkashNumber, etBkashType, etNagadNumber, etNagadType;
    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!Session.isLoggedIn(this) || !Session.ROLE_OWNER.equals(Session.role(this))) {
            finish();
            return;
        }

        setContentView(R.layout.activity_settings);
        Ui.edgeToEdge(findViewById(R.id.root), findViewById(R.id.header), findViewById(R.id.scroll));
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        swRewardEnabled = findViewById(R.id.swRewardEnabled);
        swFirstOnly = findViewById(R.id.swFirstOnly);
        swBkash = findViewById(R.id.swBkash);
        swNagad = findViewById(R.id.swNagad);
        etPct = findViewById(R.id.etPct);
        etCap = findViewById(R.id.etCap);
        etMinOrder = findViewById(R.id.etMinOrder);
        etBkashNumber = findViewById(R.id.etBkashNumber);
        etBkashType = findViewById(R.id.etBkashType);
        etNagadNumber = findViewById(R.id.etNagadNumber);
        etNagadType = findViewById(R.id.etNagadType);
        progress = findViewById(R.id.progress);

        ((Button) findViewById(R.id.btnSave)).setOnClickListener(v -> save());
        load();
    }

    private void load() {
        progress.setVisibility(View.VISIBLE);
        ApiClient.post(this, "staff_settings_get.php", ApiClient.body(), new ApiClient.Callback() {
            @Override public void onSuccess(JSONObject r) {
                if (isFinishing()) return;
                progress.setVisibility(View.GONE);
                JSONObject s = r.optJSONObject("settings");
                if (s != null) {
                    swRewardEnabled.setChecked("1".equals(s.optString("reward_enabled", "0")));
                    swFirstOnly.setChecked("1".equals(s.optString("reward_first_only", "0")));
                    etPct.setText(s.optString("reward_pct", "5"));
                    etCap.setText(s.optString("reward_cap", "50"));
                    etMinOrder.setText(s.optString("reward_min_order", "500"));
                }
                JSONArray methods = r.optJSONArray("methods");
                for (int i = 0; methods != null && i < methods.length(); i++) {
                    JSONObject m = methods.optJSONObject(i);
                    if (m == null) continue;
                    if ("bkash".equals(m.optString("code"))) {
                        swBkash.setChecked(m.optBoolean("enabled"));
                        etBkashNumber.setText(m.optString("account_number"));
                        etBkashType.setText(m.optString("account_type", "Personal"));
                    } else if ("nagad".equals(m.optString("code"))) {
                        swNagad.setChecked(m.optBoolean("enabled"));
                        etNagadNumber.setText(m.optString("account_number"));
                        etNagadType.setText(m.optString("account_type", "Personal"));
                    }
                }
            }

            @Override public void onError(String message, int statusCode) {
                if (isFinishing()) return;
                progress.setVisibility(View.GONE);
                if (statusCode != 401) Ui.toast(SettingsActivity.this, message);
            }
        });
    }

    private void save() {
        String bkashNum = etBkashNumber.getText().toString().trim();
        String nagadNum = etNagadNumber.getText().toString().trim();
        if (swBkash.isChecked() && bkashNum.isEmpty()) { Ui.toast(this, "Enter a bKash number before enabling it"); return; }
        if (swNagad.isChecked() && nagadNum.isEmpty()) { Ui.toast(this, "Enter a Nagad number before enabling it"); return; }

        JSONObject body = ApiClient.body(
                "reward_enabled", swRewardEnabled.isChecked() ? 1 : 0,
                "reward_first_only", swFirstOnly.isChecked() ? 1 : 0,
                "reward_pct", etPct.getText().toString(),
                "reward_cap", etCap.getText().toString(),
                "reward_min_order", etMinOrder.getText().toString());

        JSONArray methods = new JSONArray();
        methods.put(method("bkash", swBkash.isChecked(), bkashNum, etBkashType.getText().toString()));
        methods.put(method("nagad", swNagad.isChecked(), nagadNum, etNagadType.getText().toString()));
        try { body.put("methods", methods); } catch (Exception ignored) { }

        progress.setVisibility(View.VISIBLE);
        ApiClient.post(this, "staff_settings_update.php", body, new ApiClient.Callback() {
            @Override public void onSuccess(JSONObject r) {
                if (isFinishing()) return;
                progress.setVisibility(View.GONE);
                Ui.toast(SettingsActivity.this, "Saved");
            }

            @Override public void onError(String message, int statusCode) {
                if (isFinishing()) return;
                progress.setVisibility(View.GONE);
                if (statusCode != 401) Ui.toast(SettingsActivity.this, message);
            }
        });
    }

    private JSONObject method(String code, boolean enabled, String number, String type) {
        JSONObject o = new JSONObject();
        try {
            o.put("code", code);
            o.put("enabled", enabled);
            o.put("account_number", number);
            o.put("account_type", type.trim().isEmpty() ? "Personal" : type.trim());
        } catch (Exception ignored) { }
        return o;
    }
}