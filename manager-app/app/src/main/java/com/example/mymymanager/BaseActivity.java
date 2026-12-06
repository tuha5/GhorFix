package com.example.mymymanager;

import android.content.Context;
import android.content.res.Configuration;
import androidx.appcompat.app.AppCompatActivity;

/**
 * Every screen extends this. It stops the phone's "Font size" setting from making the app
 * larger than designed (sizes above 100% are capped at 100%).
 */
public abstract class BaseActivity extends AppCompatActivity {

    @Override
    protected void attachBaseContext(Context newBase) {
        Configuration override = new Configuration(newBase.getResources().getConfiguration());
        if (override.fontScale > 1.0f) {
            override.fontScale = 1.0f;
            applyOverrideConfiguration(override);
        }
        super.attachBaseContext(newBase);
    }
}
