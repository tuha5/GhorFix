package com.example.mymy;

import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class EditProfileActivity extends AppCompatActivity {

    public static final String PREFS = "profile_prefs";
    public static final String KEY_FIRST = "first_name";
    public static final String KEY_LAST = "last_name";
    public static final String KEY_EMAIL = "email";
    public static final String KEY_ADDRESS = "address";
    public static final String KEY_PHONE = "phone";

    private EditText etFirstName, etLastName, etEmail, etAddress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profile);
        getWindow().setStatusBarColor(Color.parseColor("#312E81"));

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        etFirstName = findViewById(R.id.etFirstName);
        etLastName = findViewById(R.id.etLastName);
        etEmail = findViewById(R.id.etEmail);
        etAddress = findViewById(R.id.etAddress);
        TextView tvPhone = findViewById(R.id.tvPhone);

        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        etFirstName.setText(prefs.getString(KEY_FIRST, ""));
        etLastName.setText(prefs.getString(KEY_LAST, ""));
        etEmail.setText(prefs.getString(KEY_EMAIL, ""));
        etAddress.setText(prefs.getString(KEY_ADDRESS, ""));

        // TODO: fill this from the number the user logged in with
        String phone = prefs.getString(KEY_PHONE, "");
        tvPhone.setText(phone.isEmpty() ? "+880 1XXX XXXXXX" : phone);

        findViewById(R.id.btnUpdate).setOnClickListener(v -> saveProfile());
    }

    private void saveProfile() {
        String first = etFirstName.getText().toString().trim();
        String last = etLastName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String address = etAddress.getText().toString().trim();

        if (first.isEmpty()) {
            etFirstName.setError("Enter your first name");
            etFirstName.requestFocus();
            return;
        }
        if (!email.isEmpty() && !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Enter a valid email address");
            etEmail.requestFocus();
            return;
        }

        // TODO: also send these values to your backend / database
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putString(KEY_FIRST, first)
                .putString(KEY_LAST, last)
                .putString(KEY_EMAIL, email)
                .putString(KEY_ADDRESS, address)
                .apply();

        Toast.makeText(this, "Profile updated", Toast.LENGTH_SHORT).show();
        finish();
    }
}