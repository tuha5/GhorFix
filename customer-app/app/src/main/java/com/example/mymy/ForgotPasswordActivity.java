package com.example.mymy;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

import java.util.regex.Pattern;

public class ForgotPasswordActivity extends AppCompatActivity {

    private static final Pattern BD_PHONE = Pattern.compile("^(?:\\+?88)?01[3-9]\\d{8}$");

    private View stepRequest, stepReset;
    private EditText etPhone, etCode, etNew, etConfirm;
    private TextView btnRequest, btnReset, tvInfo, tvHaveCode;
    private String phone = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);
        getWindow().setStatusBarColor(Color.parseColor("#312E81"));

        stepRequest = findViewById(R.id.stepRequest);
        stepReset = findViewById(R.id.stepReset);
        etPhone = findViewById(R.id.etPhone);
        etCode = findViewById(R.id.etCode);
        etNew = findViewById(R.id.etNew);
        etConfirm = findViewById(R.id.etConfirm);
        btnRequest = findViewById(R.id.btnRequest);
        btnReset = findViewById(R.id.btnReset);
        tvInfo = findViewById(R.id.tvInfo);
        tvHaveCode = findViewById(R.id.tvHaveCode);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        btnRequest.setOnClickListener(v -> requestReset());
        btnReset.setOnClickListener(v -> doReset());
        tvHaveCode.setOnClickListener(v -> {            // the user already has a code from us
            if (!validPhone()) return;
            showReset();
        });
    }

    private boolean validPhone() {
        String p = etPhone.getText().toString().replaceAll("[\\s-]", "");
        if (!BD_PHONE.matcher(p).matches()) {
            etPhone.setError("Enter a valid mobile number (01XXXXXXXXX)");
            etPhone.requestFocus();
            return false;
        }
        phone = p;
        return true;
    }

    private void showReset() {
        stepRequest.setVisibility(View.GONE);
        stepReset.setVisibility(View.VISIBLE);
    }

    private void requestReset() {
        if (!validPhone()) return;
        btnRequest.setEnabled(false);
        btnRequest.setText("Please wait...");

        ApiClient.post(this, "forgot_request.php", ApiClient.body("phone", phone),
                new ApiClient.Callback() {
                    @Override
                    public void onSuccess(JSONObject r) {
                        if (isFinishing()) return;
                        tvInfo.setText("Request received. Our team will contact you on " + phone
                                + " with a 6-digit code. Enter it here once you have it.");
                        tvInfo.setVisibility(View.VISIBLE);
                        showReset();
                    }

                    @Override
                    public void onError(String message, int statusCode) {
                        if (isFinishing()) return;
                        btnRequest.setEnabled(true);
                        btnRequest.setText("Request reset code");
                        Toast.makeText(ForgotPasswordActivity.this, message, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void doReset() {
        String code = etCode.getText().toString().trim();
        String pass = etNew.getText().toString();
        String confirm = etConfirm.getText().toString();

        if (!code.matches("\\d{6}")) { etCode.setError("Enter the 6-digit code"); return; }
        if (pass.length() < 6) { etNew.setError("Password must be at least 6 characters"); return; }
        if (!pass.equals(confirm)) { etConfirm.setError("Passwords do not match"); return; }

        btnReset.setEnabled(false);
        btnReset.setText("Please wait...");

        ApiClient.post(this, "forgot_reset.php",
                ApiClient.body("phone", phone, "code", code, "new_password", pass),
                new ApiClient.Callback() {
                    @Override
                    public void onSuccess(JSONObject r) {
                        if (isFinishing()) return;
                        Toast.makeText(ForgotPasswordActivity.this,
                                "Password changed. Please log in.", Toast.LENGTH_LONG).show();
                        Intent i = new Intent(ForgotPasswordActivity.this, AuthActivity.class);
                        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(i);
                        finish();
                    }

                    @Override
                    public void onError(String message, int statusCode) {
                        if (isFinishing()) return;
                        btnReset.setEnabled(true);
                        btnReset.setText("Change password");
                        Toast.makeText(ForgotPasswordActivity.this, message, Toast.LENGTH_LONG).show();
                    }
                });
    }
}