package com.example.mymymanager;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class LoginActivity extends BaseActivity {

    private boolean registerMode = false;

    private MaterialButtonToggleGroup toggleMode;
    private MaterialButtonToggleGroup toggleRole;
    private TextView tvTitle, tvRoleHint, tvError, tvFooter;
    private TextInputLayout tilName, tilPhone, tilCategory, tilPassword;
    private TextInputEditText etName, etPhone, etPassword;
    private MaterialAutoCompleteTextView actvCategory;
    private MaterialButton btnLogin;
    private ProgressBar progress;
    private ArrayAdapter<String> categoryAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        Ui.edgeToEdge(findViewById(R.id.root));

        toggleMode = findViewById(R.id.toggleMode);
        toggleRole = findViewById(R.id.toggleRole);
        tvTitle = findViewById(R.id.tvTitle);
        tvRoleHint = findViewById(R.id.tvRoleHint);
        tvError = findViewById(R.id.tvError);
        tvFooter = findViewById(R.id.tvFooter);
        tilName = findViewById(R.id.tilName);
        tilPhone = findViewById(R.id.tilPhone);
        tilCategory = findViewById(R.id.tilCategory);
        tilPassword = findViewById(R.id.tilPassword);
        etName = findViewById(R.id.etName);
        etPhone = findViewById(R.id.etPhone);
        etPassword = findViewById(R.id.etPassword);
        actvCategory = findViewById(R.id.actvCategory);
        btnLogin = findViewById(R.id.btnLogin);
        progress = findViewById(R.id.progress);

        categoryAdapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, new ArrayList<>());
        actvCategory.setAdapter(categoryAdapter);

        toggleMode.check(R.id.btnModeLogin);
        toggleMode.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) setMode(checkedId == R.id.btnModeRegister);
        });

        toggleRole.check(R.id.btnOwner);
        toggleRole.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) showRoleHint(checkedId);
        });
        setMode(false);

        btnLogin.setOnClickListener(v -> submit());
        etPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submit();
                return true;
            }
            return false;
        });

        // Already logged in from last time? Check the login is still valid, then go in.
        if (Session.isLoggedIn(this)) resumeSession();
    }

    // ------------------------------------------------------------ modes

    private void setMode(boolean register) {
        registerMode = register;
        showError(null);
        tilName.setError(null);
        tilPhone.setError(null);
        tilCategory.setError(null);
        tilPassword.setError(null);

        tilName.setVisibility(register ? View.VISIBLE : View.GONE);
        tilCategory.setVisibility(register ? View.VISIBLE : View.GONE);

        // There is only one owner account. It can never be created from this screen.
        findViewById(R.id.btnOwner).setVisibility(register ? View.GONE : View.VISIBLE);
        if (register && toggleRole.getCheckedButtonId() == R.id.btnOwner) toggleRole.check(R.id.btnManager);

        tvTitle.setText(register ? "Join the team" : "Welcome back");
        btnLogin.setText(register ? "Send registration" : "Log in");
        tvFooter.setText(register
                ? "The owner will approve your account before you can log in."
                : "Forgot your password? Ask the owner to reset it.");
        showRoleHint(toggleRole.getCheckedButtonId());

        if (register) loadCategories();
    }

    private void showRoleHint(int buttonId) {
        if (buttonId == R.id.btnOwner) {
            tvRoleHint.setText("Full control: prices, offers, staff and every booking.");
        } else if (buttonId == R.id.btnManager) {
            tvRoleHint.setText(registerMode
                    ? "Managers give jobs to the workers in their field."
                    : "Assign jobs in your field to your free workers.");
        } else {
            tvRoleHint.setText(registerMode
                    ? "Workers receive jobs from their manager."
                    : "See and finish the jobs given to you.");
        }
    }

    private String selectedRole() {
        int id = toggleRole.getCheckedButtonId();
        if (id == R.id.btnManager) return Session.ROLE_MANAGER;
        if (id == R.id.btnWorker) return Session.ROLE_WORKER;
        return Session.ROLE_OWNER;
    }

    private void setBusy(boolean busy) {
        btnLogin.setEnabled(!busy);
        progress.setVisibility(busy ? View.VISIBLE : View.GONE);
    }

    private void showError(String message) {
        tvError.setText(message);
        tvError.setVisibility(message == null ? View.GONE : View.VISIBLE);
    }

    private String text(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }

    private void submit() {
        if (registerMode) attemptRegister();
        else attemptLogin();
    }

    // ------------------------------------------------------------ fields of work

    private void loadCategories() {
        if (categoryAdapter.getCount() > 0) return;
        ApiClient.post(this, "staff_categories.php", ApiClient.body(), new ApiClient.Callback() {
            @Override public void onSuccess(JSONObject response) {
                if (isFinishing()) return;
                JSONArray arr = response.optJSONArray("categories");
                categoryAdapter.clear();
                if (arr != null) {
                    for (int i = 0; i < arr.length(); i++) categoryAdapter.add(arr.optString(i));
                }
                categoryAdapter.notifyDataSetChanged();
            }

            @Override public void onError(String message, int statusCode) {
                if (isFinishing()) return;
                showError(message);
            }
        });
    }

    // ------------------------------------------------------------ login

    private void attemptLogin() {
        showError(null);
        tilPhone.setError(null);
        tilPassword.setError(null);

        String phone = text(etPhone);
        String password = etPassword.getText() == null ? "" : etPassword.getText().toString().trim();

        if (phone.length() < 11) {
            tilPhone.setError("Enter your mobile number");
            return;
        }
        if (password.isEmpty()) {
            tilPassword.setError("Enter your password");
            return;
        }

        setBusy(true);
        ApiClient.post(this, "staff_login.php",
                ApiClient.body("phone", phone, "password", password, "role", selectedRole()),
                new ApiClient.Callback() {
                    @Override public void onSuccess(JSONObject response) {
                        if (isFinishing()) return;
                        Session.save(LoginActivity.this, response);
                        openDashboard();
                    }

                    @Override public void onError(String message, int statusCode) {
                        if (isFinishing()) return;
                        setBusy(false);
                        showError(message);
                    }
                });
    }

    // ------------------------------------------------------------ register

    private void attemptRegister() {
        showError(null);
        tilName.setError(null);
        tilPhone.setError(null);
        tilCategory.setError(null);
        tilPassword.setError(null);

        String name = text(etName);
        String phone = text(etPhone);
        String category = actvCategory.getText() == null ? "" : actvCategory.getText().toString().trim();
        String password = etPassword.getText() == null ? "" : etPassword.getText().toString().trim();

        if (name.length() < 2) {
            tilName.setError("Enter your full name");
            return;
        }
        if (phone.length() < 11) {
            tilPhone.setError("Enter a valid mobile number");
            return;
        }
        if (category.isEmpty()) {
            tilCategory.setError("Choose your field of work");
            return;
        }
        if (password.length() < 8) {
            tilPassword.setError("Use at least 8 characters");
            return;
        }

        setBusy(true);
        ApiClient.post(this, "staff_register.php",
                ApiClient.body("name", name, "phone", phone, "password", password,
                        "role", selectedRole(), "category", category),
                new ApiClient.Callback() {
                    @Override public void onSuccess(JSONObject response) {
                        if (isFinishing()) return;
                        setBusy(false);
                        new MaterialAlertDialogBuilder(LoginActivity.this)
                                .setTitle("Registration sent")
                                .setMessage(response.optString("message",
                                        "You can log in after the owner approves you."))
                                .setCancelable(false)
                                .setPositiveButton("OK", (d, w) -> {
                                    etPassword.setText("");
                                    toggleMode.check(R.id.btnModeLogin);
                                })
                                .show();
                    }

                    @Override public void onError(String message, int statusCode) {
                        if (isFinishing()) return;
                        setBusy(false);
                        showError(message);
                    }
                });
    }

    // ------------------------------------------------------------ saved login

    private void resumeSession() {
        setBusy(true);
        ApiClient.post(this, "staff_me.php", ApiClient.body(), new ApiClient.Callback() {
            @Override public void onSuccess(JSONObject response) {
                if (isFinishing()) return;
                Session.saveProfile(LoginActivity.this, response.optJSONObject("staff"));
                openDashboard();
            }

            @Override public void onError(String message, int statusCode) {
                if (isFinishing()) return;
                setBusy(false);
                // 401: ApiClient already cleared the login and reopened this screen
                if (statusCode != 401) showError(message);
            }
        });
    }

    private void openDashboard() {
        Intent i = new Intent(this, DashboardActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }
}
