package com.example.mymy;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class ProfileFragment extends Fragment {

    private TextView tvWallet;

    public ProfileFragment() {
        super(R.layout.fragment_profile);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        view.findViewById(R.id.profileCard).setOnClickListener(v -> open(EditProfileActivity.class));

        LinearLayout main = view.findViewById(R.id.menuCardMain);
        LinearLayout secondary = view.findViewById(R.id.menuCardSecondary);

        // ---------- Main menu ----------
        addRow(main, R.drawable.ic_person, "Edit profile", null,
                () -> open(EditProfileActivity.class), false);

        addRow(main, R.drawable.ic_payment, "Payment methods (bKash, Nagad, Card)", null,
                () -> open(PaymentMethodsActivity.class), false);

        tvWallet = addRow(main, R.drawable.ic_wallet, "Wallet", "৳0",
                () -> open(WalletActivity.class), false).findViewById(R.id.tvValue);

        addRow(main, R.drawable.ic_receipt, "Outstanding Payment", null,
                () -> open(OutstandingPaymentActivity.class), false);

        addRow(main, R.drawable.ic_gift, "Refer a friend, Get ৳50", null,
                () -> open(ReferralActivity.class), false);

        addRow(main, R.drawable.ic_redeem, "Redeem Referral Code", null,
                this::showRedeemDialog, false);

        addRow(main, R.drawable.ic_location, "Saved locations", null,
                () -> open(SavedAddressesActivity.class), false);

        addRow(main, R.drawable.ic_notifications, "Notifications", null,
                () -> open(NotificationsActivity.class), false);

        addRow(main, R.drawable.ic_support, "Support", null,
                () -> ((MainActivity) requireActivity()).selectTab(MainActivity.TAB_HELP), true);

        // ---------- Secondary menu ----------
        addRow(secondary, R.drawable.ic_description, "Terms & Conditions", null,
                () -> openLegal(LegalActivity.TERMS), false);

        addRow(secondary, R.drawable.ic_lock, "Privacy Policy", null,
                () -> startActivity(new Intent(Intent.ACTION_VIEW,
                        android.net.Uri.parse(DeleteAccountActivity.PRIVACY_URL))), false);

        addRow(secondary, R.drawable.ic_logout, "Log out", null,
                this::confirmLogout, false);

        addRow(secondary, R.drawable.ic_delete, "Account Deletion", null,
                this::confirmDelete, true);
    }

    @Override
    public void onResume() {
        super.onResume();
        loadUserInfo();
        loadWallet();
    }

    private void loadWallet() {
        ApiClient.post(requireContext(), "wallet_balance.php", ApiClient.body(),
                new ApiClient.Callback() {
                    @Override
                    public void onSuccess(org.json.JSONObject r) {
                        if (!isAdded() || tvWallet == null) return;
                        tvWallet.setText("৳" + r.optInt("balance"));
                    }

                    @Override
                    public void onError(String message, int statusCode) { /* keep the old value */ }
                });
    }

    private void loadUserInfo() {
        View root = getView();
        if (root == null) return;
        SharedPreferences p = requireContext()
                .getSharedPreferences(EditProfileActivity.PREFS, Context.MODE_PRIVATE);
        String name = (p.getString(EditProfileActivity.KEY_FIRST, "") + " "
                + p.getString(EditProfileActivity.KEY_LAST, "")).trim();
        String address = p.getString(EditProfileActivity.KEY_ADDRESS, "");
        ((TextView) root.findViewById(R.id.tvUserName)).setText(name.isEmpty() ? "Guest" : name);
        ((TextView) root.findViewById(R.id.tvUserLocation))
                .setText(address.isEmpty() ? "Chattogram, Bangladesh" : address);
    }

    private void open(Class<?> cls) {
        startActivity(new Intent(requireContext(), cls));
    }

    private void openLegal(int type) {
        Intent i = new Intent(requireContext(), LegalActivity.class);
        i.putExtra(LegalActivity.EXTRA_TYPE, type);
        startActivity(i);
    }

    // ---------------------------------------------------------- Redeem code

    private void showRedeemDialog() {
        View dv = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_redeem_code, null);
        EditText et = dv.findViewById(R.id.etCode);

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setView(dv).create();
        if (dialog.getWindow() != null)
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        dv.findViewById(R.id.btnCancel).setOnClickListener(v -> dialog.dismiss());
        dv.findViewById(R.id.btnApply).setOnClickListener(v -> {
            String code = et.getText().toString().trim().toUpperCase();
            if (!code.matches("[A-Z0-9]{8}")) {
                et.setError("Enter the 8-character code");
                return;
            }
            v.setEnabled(false);
            ApiClient.post(requireContext(), "referral_redeem.php",
                    ApiClient.body("code", code), new ApiClient.Callback() {
                        @Override
                        public void onSuccess(org.json.JSONObject r) {
                            if (!isAdded()) return;
                            dialog.dismiss();
                            Toast.makeText(requireContext(),
                                    r.optString("message", "Code applied"), Toast.LENGTH_LONG).show();
                        }

                        @Override
                        public void onError(String message, int statusCode) {
                            if (!isAdded()) return;
                            v.setEnabled(true);
                            et.setError(message);   // e.g. "This code does not exist"
                        }
                    });

            // TODO (API): ApiClient.post(ctx, "referral_redeem.php", ApiClient.body("code", code), ...)
            // Server must check: code exists, not own code, user has no earlier redemption,
            // then credit ৳50 to both wallets.
            // TODO (API): ...
            dialog.dismiss();
            Toast.makeText(requireContext(),
                    "Code " + code + " saved. It will be verified when the server is connected.",
                    Toast.LENGTH_LONG).show();
        });
        dialog.show();
    }

    // --------------------------------------------------------------- Logout

    private void confirmLogout() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Log out?")
                .setMessage("You will need to sign in again to book services.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Log out", (d, w) -> {
                    final Context app = requireContext().getApplicationContext();
                    // The token is attached automatically, so call BEFORE clearing the session
                    ApiClient.post(app, "logout.php", ApiClient.body(), new ApiClient.Callback() {
                        @Override public void onSuccess(org.json.JSONObject r) { finishLogout(app); }
                        @Override public void onError(String message, int statusCode) { finishLogout(app); }
                    });
                }).show();
    }

    // --------------------------------------------------------------- Delete account

    private void confirmDelete() {
        // The password check and the "are you sure" dialog are on the next screen
        open(DeleteAccountActivity.class);
    }

    private void finishLogout(Context app) {
        Session.clear(app);
        Intent i = new Intent(app, AuthActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        app.startActivity(i);
    }

    // ------------------------------------------------------------- Row maker

    private View addRow(LinearLayout parent, int iconRes, String title, @Nullable String value,
                        Runnable action, boolean isLast) {
        View row = LayoutInflater.from(requireContext())
                .inflate(R.layout.item_profile_menu, parent, false);
        ((ImageView) row.findViewById(R.id.ivIcon)).setImageResource(iconRes);
        ((TextView) row.findViewById(R.id.tvTitle)).setText(title);
        TextView tvValue = row.findViewById(R.id.tvValue);
        if (value != null) {
            tvValue.setText(value);
            tvValue.setVisibility(View.VISIBLE);
        }
        if (isLast) row.findViewById(R.id.rowDivider).setVisibility(View.GONE);
        row.findViewById(R.id.rowRoot).setOnClickListener(v -> action.run());
        parent.addView(row);
        return row;
    }
}