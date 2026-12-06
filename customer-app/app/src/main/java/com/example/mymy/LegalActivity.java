package com.example.mymy;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class LegalActivity extends AppCompatActivity {

    public static final String EXTRA_TYPE = "type";
    public static final int TERMS = 0, PRIVACY = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_legal);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        boolean terms = getIntent().getIntExtra(EXTRA_TYPE, TERMS) == TERMS;
        ((TextView) findViewById(R.id.tvTitle)).setText(terms ? "Terms & Conditions" : "Privacy Policy");
        ((TextView) findViewById(R.id.tvBody)).setText(terms ? TERMS_TEXT : PRIVACY_TEXT);
    }

    // PLACEHOLDER TEXT: replace with legal text reviewed by a qualified person.
    private static final String TERMS_TEXT =
            "1. Using the app\nYou must provide accurate information when creating an account and booking a service.\n\n"
                    + "2. Bookings\nA booking is confirmed once a professional is assigned. Prices shown are estimates and may change if the job scope changes.\n\n"
                    + "3. Cancellations\nYou may cancel or reschedule from the Bookings tab. Late cancellations may incur a fee.\n\n"
                    + "4. Payments\nYou can pay cash after service or through supported digital methods.\n\n"
                    + "5. Liability\n[Add your company's liability terms here.]\n\n"
                    + "6. Contact\n[Add your support email and address here.]";

    private static final String PRIVACY_TEXT =
            "1. What we collect\nName, phone number, email, saved addresses and booking history.\n\n"
                    + "2. How we use it\nTo create your account, match you with professionals, process payments and send booking updates.\n\n"
                    + "3. Sharing\nYour name, phone and address are shared with the assigned professional only for the booking.\n\n"
                    + "4. Payments\nWe do not store card numbers. Card payments are handled by the payment gateway.\n\n"
                    + "5. Your rights\nYou can edit your profile and request account deletion by contacting support.\n\n"
                    + "6. Contact\n[Add your support email here.]";
}