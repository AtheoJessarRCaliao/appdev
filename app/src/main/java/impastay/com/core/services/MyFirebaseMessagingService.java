package impastay.com.core.services;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;
import impastay.com.MainActivity;
import impastay.com.R;
import impastay.com.core.constants.FirestoreContract;
import impastay.com.core.utils.NotificationHelper;
import impastay.com.ui.chat.ChatActivity;

import java.util.Map;

public class MyFirebaseMessagingService extends FirebaseMessagingService {

    // Using new IDs to force fresh channel creation with sound enabled
    public static final String CHANNEL_ID_BOOKING = "booking_notifications_v2";
    public static final String CHANNEL_ID_CHAT = "chat_notifications_v2";

    @Override
    public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
        super.onMessageReceived(remoteMessage);

        Map<String, String> data = remoteMessage.getData();
        String type = data.get("type");

        // Force notification display and SAVE to Firestore regardless of app state
        if ("chat".equals(type)) {
            String title = data.get("senderName") != null ? data.get("senderName") : "New Message";
            String body = data.get("message");
            String conversationId = data.get("conversationId");
            NotificationHelper.showAndSaveNotification(this, title, body, "MESSAGE_RECEIVED", conversationId);
        } else if (remoteMessage.getNotification() != null) {
            String title = remoteMessage.getNotification().getTitle();
            String body = remoteMessage.getNotification().getBody();
            NotificationHelper.showAndSaveNotification(this, title, body, "BOOKING_REQUEST", null);
        } else if (data.containsKey("title") && data.containsKey("body")) {
            NotificationHelper.showAndSaveNotification(this, data.get("title"), data.get("body"), "BOOKING_REQUEST", null);
        }
    }

    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
        updateTokenInFirestore(token);
    }

    private void updateTokenInFirestore(String token) {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid != null) {
            FirebaseFirestore.getInstance().collection(FirestoreContract.COLLECTION_USERS)
                    .document(uid)
                    .update("fcmToken", token);
        }
    }
}
