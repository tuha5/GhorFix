package com.example.mymy;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.util.Patterns;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.splashscreen.SplashScreen;

import java.util.regex.Pattern;
public class AuthActivity extends AppCompatActivity {

    // 01X XXXXXXXX, optionally written as +8801... or 8801...
    private static final Pattern BD_PHONE = Pattern.compile("^(?:\\+?88)?01[3-9]\\d{8}$");
    private View formLogin, formRegister, strengthBox;
    private TextView tabLogin, tabRegister, tvTitle, tvSubtitle, tvStrength;
    private TextView btnLogin, btnRegister;
    private EditText etLoginPhone, etLoginPassword;
    private EditText etFirstName, etLastName, etRegPhone, etRegEmail, etRegPassword, etRegConfirm;
    private CheckBox cbTerms;
    private View[] bars;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SplashScreen.installSplashScreen(this);

        if (Session.isLoggedIn(this)) {
            goToMain();
            return;
        }
        setContentView(R.layout.activity_auth);
        getWindow().setStatusBarColor(Color.parseColor("#312E81"));

        formLogin = findViewById(R.id.formLogin);
        formRegister = findViewById(R.id.formRegister);
        strengthBox = findViewById(R.id.strengthBox);
        tabLogin = findViewById(R.id.tabLogin);
        tabRegister = findViewById(R.id.tabRegister);
        tvTitle = findViewById(R.id.tvTitle);
        tvSubtitle = findViewById(R.id.tvSubtitle);
        tvStrength = findViewById(R.id.tvStrength);
        btnLogin = findViewById(R.id.btnLogin);
        btnRegister = findViewById(R.id.btnRegister);

        etLoginPhone = findViewById(R.id.etLoginPhone);
        etLoginPassword = findViewById(R.id.etLoginPassword);
        etFirstName = findViewById(R.id.etFirstName);
        etLastName = findViewById(R.id.etLastName);
        etRegPhone = findViewById(R.id.etRegPhone);
        etRegEmail = findViewById(R.id.etRegEmail);
        etRegPassword = findViewById(R.id.etRegPassword);
        etRegConfirm = findViewById(R.id.etRegConfirm);
        cbTerms = findViewById(R.id.cbTerms);

        bars = new View[]{findViewById(R.id.bar1), findViewById(R.id.bar2),
                findViewById(R.id.bar3), findViewById(R.id.bar4)};

        tabLogin.setOnClickListener(v -> showMode(true));
        tabRegister.setOnClickListener(v -> showMode(false));

        setupPasswordToggle(etLoginPassword, findViewById(R.id.ivLoginEye));
        setupPasswordToggle(etRegPassword, findViewById(R.id.ivRegEye));
        setupPasswordToggle(etRegConfirm, findViewById(R.id.ivConfirmEye));

        etRegPassword.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { updateStrength(s.toString()); }
        });

        btnLogin.setOnClickListener(v -> attemptLogin());
        btnRegister.setOnClickListener(v -> attemptRegister());

        findViewById(R.id.tvForgot).setOnClickListener(v ->
                startActivity(new Intent(this, ForgotPasswordActivity.class)));

        findViewById(R.id.tvGuest).setOnClickListener(v -> {
            if (getIntent().getBooleanExtra("FROM_GUEST", false)) finish();   // back to browsing
            else goToMain();
        });

        showMode(true);
    }

    // ---------------------------------------------------------------- mode switch

    private void showMode(boolean login) {
        tabLogin.setBackgroundResource(login ? R.drawable.bg_tab_selected : 0);
        tabRegister.setBackgroundResource(login ? 0 : R.drawable.bg_tab_selected);
        tabLogin.setTextColor(Color.parseColor(login ? "#FFFFFF" : "#334155"));
        tabRegister.setTextColor(Color.parseColor(login ? "#334155" : "#FFFFFF"));

        tvTitle.setText(login ? "Welcome back" : "Create account");
        tvSubtitle.setText(login ? "Log in to book your services" : "Sign up in less than a minute");

        final View in = login ? formLogin : formRegister;
        final View out = login ? formRegister : formLogin;
        if (in.getVisibility() == View.VISIBLE) return;

        out.animate().alpha(0f).setDuration(120).withEndAction(() -> {
            out.setVisibility(View.GONE);
            out.setAlpha(1f);
            in.setAlpha(0f);
            in.setVisibility(View.VISIBLE);
            in.animate().alpha(1f).setDuration(160).start();
        }).start();
    }

    // ---------------------------------------------------------------- login

    private void attemptLogin() {
        String phone = etLoginPhone.getText().toString().trim();
        String password = etLoginPassword.getText().toString();

        if (!isValidPhone(phone)) {
            fail(etLoginPhone, "Enter a valid mobile number (01XXXXXXXXX)");
            return;
        }
        if (password.length() < 6) {
            fail(etLoginPassword, "Password must be at least 6 characters");
            return;
        }

        setLoading(btnLogin, true, "Login");

        // TODO: call your login API with toInternational(phone) and password.
        // On success go to the app, on failure call setLoading(btnLogin, false, "Login")
        // and show the error message. The delay below only simulates the request.
        ApiClient.post(this, "login.php",
                ApiClient.body("phone", phone, "password", password),
                new ApiClient.Callback() {
                    @Override
                    public void onSuccess(org.json.JSONObject response) {
                        Session.save(AuthActivity.this, response);
                        setLoading(btnLogin, false, "Login");
                        goToMain();
                    }

                    @Override
                    public void onError(String message, int statusCode) {
                        setLoading(btnLogin, false, "Login");
                        Toast.makeText(AuthActivity.this, message, Toast.LENGTH_LONG).show();
                    }
                });
    }

    // ---------------------------------------------------------------- register

    private void attemptRegister() {
        String first = etFirstName.getText().toString().trim();
        String phone = etRegPhone.getText().toString().trim();
        String email = etRegEmail.getText().toString().trim();
        String password = etRegPassword.getText().toString();
        String confirm = etRegConfirm.getText().toString();

        if (first.isEmpty()) {
            fail(etFirstName, "Enter your first name");
            return;
        }
        if (!isValidPhone(phone)) {
            fail(etRegPhone, "Enter a valid mobile number (01XXXXXXXXX)");
            return;
        }
        if (!email.isEmpty() && !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            fail(etRegEmail, "Enter a valid email address");
            return;
        }
        if (password.length() < 6) {
            fail(etRegPassword, "Password must be at least 6 characters");
            return;
        }
        if (!password.equals(confirm)) {
            fail(etRegConfirm, "Passwords do not match");
            return;
        }
        if (!cbTerms.isChecked()) {
            Toast.makeText(this, "Please accept the Terms & Conditions", Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(btnRegister, true, "Create Account");

        // TODO: call your register API with first name, last name, toInternational(phone),
        // email and password (then verify the number with an OTP if you want).
        // The delay below only simulates the request.
        ApiClient.post(this, "register.php",
                ApiClient.body("first_name", first,
                        "last_name", etLastName.getText().toString().trim(),
                        "phone", phone, "email", email, "password", password),
                new ApiClient.Callback() {
                    @Override
                    public void onSuccess(org.json.JSONObject response) {
                        Session.save(AuthActivity.this, response);
                        setLoading(btnRegister, false, "Create Account");
                        Toast.makeText(AuthActivity.this, "Account created", Toast.LENGTH_SHORT).show();
                        goToMain();
                    }

                    @Override
                    public void onError(String message, int statusCode) {
                        setLoading(btnRegister, false, "Create Account");
                        Toast.makeText(AuthActivity.this, message, Toast.LENGTH_LONG).show();
                    }
                });
    }

    // ---------------------------------------------------------------- helpers

    private boolean isValidPhone(String phone) {
        return BD_PHONE.matcher(phone.replace(" ", "").replace("-", "")).matches();
    }

    /** Converts 01XXXXXXXXX / 8801XXXXXXXXX / +8801XXXXXXXXX into +8801XXXXXXXXX for your backend */
    private String toInternational(String phone) {
        String p = phone.replace(" ", "").replace("-", "").replace("+", "");
        if (p.startsWith("88")) p = p.substring(2);
        return "+88" + p;
    }

    private void fail(EditText field, String message) {
        field.setError(message);
        field.requestFocus();
    }

    private void setLoading(TextView button, boolean loading, String normalText) {
        button.setEnabled(!loading);
        button.setAlpha(loading ? 0.6f : 1f);
        button.setText(loading ? "Please wait..." : normalText);
    }

    private void setupPasswordToggle(EditText field, ImageView eye) {
        eye.setOnClickListener(v -> {
            boolean hidden = field.getTransformationMethod() instanceof PasswordTransformationMethod;
            field.setTransformationMethod(hidden
                    ? HideReturnsTransformationMethod.getInstance()
                    : PasswordTransformationMethod.getInstance());
            eye.setImageResource(hidden ? R.drawable.ic_visibility : R.drawable.ic_visibility_off);
            field.setSelection(field.getText().length());
        });
    }

    private void updateStrength(String password) {
        if (password.isEmpty()) {
            strengthBox.setVisibility(View.GONE);
            return;
        }
        strengthBox.setVisibility(View.VISIBLE);

        int score = 0;
        if (password.length() >= 8) score++;
        if (password.matches(".*\\d.*")) score++;
        if (password.matches(".*[a-z].*") && password.matches(".*[A-Z].*")) score++;
        if (password.matches(".*[^A-Za-z0-9].*")) score++;
        if (score == 0) score = 1;

        String[] labels = {"Weak", "Fair", "Good", "Strong"};
        String[] colors = {"#E53935", "#FB8C00", "#7CB342", "#2E7D32"};
        int color = Color.parseColor(colors[score - 1]);

        for (int i = 0; i < bars.length; i++) {
            bars[i].setBackgroundColor(i < score ? color : Color.parseColor("#E2E8F0"));
        }
        tvStrength.setText(labels[score - 1]);
        tvStrength.setTextColor(color);
    }

    private void goToMain() {
        if (getIntent().getBooleanExtra("FROM_GUEST", false)) {
            setResult(RESULT_OK);          // MainActivity was already open: just return to it
            finish();
            return;
        }
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}