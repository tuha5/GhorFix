package com.example.mymymanager;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.app.TaskStackBuilder;

import com.google.firebase.messaging.FirebaseMessaging;

import org.json.JSONObject;

/** Everything about push notifications on the phone */
public class Push {

    public static final String CHANNEL_JOBS = "jobs";

    /** Android 8+ needs a channel before any notification can be shown */
    public static void createChannel(Context c) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationChannel ch = new NotificationChannel(
                CHANNEL_JOBS, "Jobs and updates", NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("New job assignments and completed jobs");
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm != null) nm.createNotificationChannel(ch);
    }

    /** Gets this phone's Firebase token and gives it to our server (only when logged in) */
    public static void registerDevice(Context c) {
        final Context app = c.getApplicationContext();
        if (!Session.isLoggedIn(app)) return;
        FirebaseMessaging.getInstance().getToken().addOnCompleteListener(task -> {
            if (task.isSuccessful() && task.getResult() != null) sendToken(app, task.getResult());
        });
    }

    public static void sendToken(Context c, String token) {
        if (!Session.isLoggedIn(c)) return;
        ApiClient.post(c, "staff_register_device.php", ApiClient.body("fcm_token", token),
                new ApiClient.Callback() {
                    @Override public void onSuccess(JSONObject response) { }
                    @Override public void onError(String message, int statusCode) { }
                });
    }

    /** Shows a notification. Tapping it opens the notification list with the dashboard behind it. */
    @SuppressLint("MissingPermission")
    public static void show(Context c, String title, String body, int notifId) {
        createChannel(c);
        NotificationManagerCompat nm = NotificationManagerCompat.from(c);
        if (!nm.areNotificationsEnabled()) return;

        PendingIntent open = TaskStackBuilder.create(c)
                .addNextIntentWithParentStack(new Intent(c, NotificationsActivity.class))
                .getPendingIntent(notifId, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        Notification n = new NotificationCompat.Builder(c, CHANNEL_JOBS)
                .setSmallIcon(R.drawable.ic_notifications)
                .setColor(c.getColor(R.color.brand))
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(open)
                .build();
        nm.notify(notifId, n);
    }
}
