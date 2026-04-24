package impastay.com.core.utils;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import impastay.com.MainActivity;
import impastay.com.R;
import impastay.com.core.services.MyFirebaseMessagingService;
import com.example.unit_owner.core.models.Notification;

import java.util.Date;

public class NotificationHelper {

    public static void showAndSaveNotification(Context context, String title, String body, String type, String relatedId) {
        // 1. Show the local notification pop-up
        showLocalNotification(context, title, body);

        // 2. Save to Firestore so it appears on the Notifications page
        saveNotificationToFirestore(title, body, type, relatedId);
    }

    public static void showLocalNotification(Context context, String title, String body) {
        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        Uri defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    MyFirebaseMessagingService.CHANNEL_ID_BOOKING,
                    "Reservations",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("New booking alerts");
            channel.enableLights(true);
            channel.enableVibration(true);
            
            AudioAttributes audioAttributes = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();
            channel.setSound(defaultSoundUri, audioAttributes);
            
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }

        Intent intent = new Intent(context, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(context, (int) System.currentTimeMillis(), intent,
                PendingIntent.FLAG_ONE_SHOT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder notificationBuilder = new NotificationCompat.Builder(context, MyFirebaseMessagingService.CHANNEL_ID_BOOKING)
                .setSmallIcon(R.drawable.ic_invoice)
                .setContentTitle(title)
                .setContentText(body)
                .setAutoCancel(true)
                .setSound(defaultSoundUri)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setContentIntent(pendingIntent);

        if (notificationManager != null) {
            notificationManager.notify((int) System.currentTimeMillis(), notificationBuilder.build());
        }
    }

    private static void saveNotificationToFirestore(String title, String body, String type, String relatedId) {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) return;

        Notification notification = new Notification();
        notification.receiverId = uid;
        notification.title = title;
        notification.body = body;
        notification.type = type;
        notification.relatedId = relatedId;
        notification.isRead = false;
        notification.createdAt = new Date();

        FirebaseFirestore.getInstance().collection("notifications")
                .add(notification);
    }
}
