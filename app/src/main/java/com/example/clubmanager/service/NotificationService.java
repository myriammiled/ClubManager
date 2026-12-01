package com.example.clubmanager.service;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

import androidx.core.app.NotificationCompat;

import com.example.clubmanager.R;
import com.example.clubmanager.controller.LoginActivity;

/**
 * Service (tâche de fond sans interface) qui affiche une notification
 * dans la barre de notification, puis s'arrête.
 *
 * Il est lancé depuis une activité avec un Intent explicite :
 *   Intent i = new Intent(this, NotificationService.class);
 *   i.putExtra(NotificationService.EXTRA_TITRE, "...");
 *   i.putExtra(NotificationService.EXTRA_MESSAGE, "...");
 *   startService(i);
 */
public class NotificationService extends Service {

    public static final String EXTRA_TITRE = "titre";
    public static final String EXTRA_MESSAGE = "message";
    private static final String CHANNEL_ID = "canal_club";

    private static int compteurNotifications = 1;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null) {
            String titre = intent.getStringExtra(EXTRA_TITRE);
            String message = intent.getStringExtra(EXTRA_MESSAGE);
            afficherNotification(titre, message);
        }
        // Le travail est terminé : le service s'arrête lui-même
        stopSelf(startId);
        return START_NOT_STICKY;
    }

    private void afficherNotification(String titre, String message) {
        NotificationManager manager =
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);

        // Depuis Android 8 (API 26), une notification doit appartenir à un canal
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel canal = new NotificationChannel(CHANNEL_ID,
                    getResources().getString(R.string.canal_notification),
                    NotificationManager.IMPORTANCE_DEFAULT);
            manager.createNotificationChannel(canal);
        }

        // PendingIntent : ouvrir l'application quand l'utilisateur touche la notification
        Intent intentOuvrir = new Intent(this, LoginActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, intentOuvrir,
                PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(titre)
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        manager.notify(compteurNotifications, builder.build());
        compteurNotifications++;
    }

    @Override
    public IBinder onBind(Intent intent) {
        // Service non lié (started service)
        return null;
    }
}
