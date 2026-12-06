package com.example.mymy;

import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

public class DeleteAccountActivity extends AppCompatActivity {

    // Put the address where you will host privacy.html (Part 3)
    public static final String PRIVACY_URL = "https://academy.geniuszoo.com/privacy.html";
    private EditText etPassword;
    private TextView btnDelete;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_delete_account);
        getWindow().setStatusBarColor(Color.parseColor("#312E81"));

        etPassword = findViewById(R.id.etPassword);
        btnDelete = findViewById(R.id.btnDelete);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.tvPrivacy).setOnClickListener(v ->
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_URL))));
        btnDelete.setOnClickListener(v -> confirm());
    }

    private void confirm() {
        if (etPassword.getText().toString().isEmpty()) {
            etPassword.setError("Enter your password to continue");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Delete your account?")
                .setMessage("This cannot be undone. Your profile will be erased and you will be logged out.")
                .setPositiveButton("Delete", (d, w) -> deleteNow())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteNow() {
        btnDelete.setEnabled(false);
        btnDelete.setText("Please wait...");

        ApiClient.post(this, "delete_account.php",
                ApiClient.body("password", etPassword.getText().toString()),
                new ApiClient.Callback() {
                    @Override
                    public void onSuccess(JSONObject r) {
                        Session.clear(DeleteAccountActivity.this);
                        Toast.makeText(DeleteAccountActivity.this, "Your account was deleted",
                                Toast.LENGTH_LONG).show();
                        Intent i = new Intent(DeleteAccountActivity.this, AuthActivity.class);
                        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(i);
                    }

                    @Override
                    public void onError(String message, int statusCode) {
                        if (isFinishing()) return;
                        btnDelete.setEnabled(true);
                        btnDelete.setText("Delete my account");
                        Toast.makeText(DeleteAccountActivity.this, message, Toast.LENGTH_LONG).show();
                    }
                });
    }
}