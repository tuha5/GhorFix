package com.example.mymymanager;

import androidx.annotation.NonNull;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.Map;

/** Firebase calls this when a push arrives (even when the app is closed) */
public class MyFirebaseService extends FirebaseMessagingService {

    /** The phone got a new token: tell our server */
    @Override
    public void onNewToken(@NonNull String token) {
        Push.sendToken(getApplicationContext(), token);
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage message) {
        Map<String, String> data = message.getData();
        String title = data.get("title");
        String body = data.get("body");
        if (title == null || title.isEmpty()) return;

        int id = (int) (System.currentTimeMillis() / 1000);
        try {
            String n = data.get("notif_id");
            if (n != null) id = Integer.parseInt(n);
        } catch (NumberFormatException ignored) { }

        Push.show(this, title, body == null ? "" : body, id);
    }
}
