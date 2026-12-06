package com.example.mymy;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

public class SavedAddressesActivity extends AppCompatActivity {

    private LinearLayout container;
    private TextView tvEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_saved_addresses);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        container = findViewById(R.id.addressContainer);
        tvEmpty = findViewById(R.id.tvEmpty);
        findViewById(R.id.btnAddAddress).setOnClickListener(v -> showAddDialog());
        render();
    }

    private void render() {
        container.removeAllViews();
        List<AddressStore.Item> items = AddressStore.list(this);
        tvEmpty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);

        for (int i = 0; i < items.size(); i++) {
            final int index = i;
            AddressStore.Item it = items.get(i);
            View row = LayoutInflater.from(this).inflate(R.layout.item_saved_address, container, false);
            ((TextView) row.findViewById(R.id.tvLabel)).setText(it.label);
            ((TextView) row.findViewById(R.id.tvAddress)).setText(it.address);
            row.findViewById(R.id.btnDelete).setOnClickListener(v ->
                    new AlertDialog.Builder(this)
                            .setMessage("Delete \"" + it.label + "\"?")
                            .setNegativeButton("Cancel", null)
                            .setPositiveButton("Delete", (d, w) -> {
                                AddressStore.remove(this, index);
                                render();
                            }).show());
            container.addView(row);
        }
    }

    private void showAddDialog() {
        View dv = LayoutInflater.from(this).inflate(R.layout.dialog_add_address, null);
        EditText etLabel = dv.findViewById(R.id.etLabel);
        EditText etAddress = dv.findViewById(R.id.etAddress);

        // quick label chips
        int[] chipIds = {R.id.chipHome, R.id.chipOffice, R.id.chipOther};
        String[] labels = {"Home", "Office", "Other"};
        for (int i = 0; i < chipIds.length; i++) {
            final String l = labels[i];
            dv.findViewById(chipIds[i]).setOnClickListener(v -> etLabel.setText(l));
        }

        AlertDialog dialog = new AlertDialog.Builder(this).setView(dv).create();
        if (dialog.getWindow() != null)
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        dv.findViewById(R.id.btnCancel).setOnClickListener(v -> dialog.dismiss());
        dv.findViewById(R.id.btnSave).setOnClickListener(v -> {
            String label = etLabel.getText().toString().trim();
            String address = etAddress.getText().toString().trim();
            if (label.isEmpty()) { etLabel.setError("Required"); return; }
            if (address.length() < 8) { etAddress.setError("Enter the full address"); return; }
            AddressStore.add(this, label, address);
            dialog.dismiss();
            Toast.makeText(this, "Address saved", Toast.LENGTH_SHORT).show();
            render();
        });
        dialog.show();
    }
}