package impastay.com;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import com.cloudinary.android.MediaManager;
import impastay.com.core.services.MyFirebaseMessagingService;
import java.util.HashMap;
import java.util.Map;

public class MainApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        
        // Initialize Cloudinary
        Map<String, String> config = new HashMap<>();
        config.put("cloud_name", "dvhbvzjbe");
        config.put("secure", "true");
        MediaManager.init(this, config);

        // Pre-create notification channels on app startup
        createNotificationChannels();
    }

    private void createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager == null) return;

            Uri defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            AudioAttributes audioAttributes = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();

            // Reservations Channel
            NotificationChannel bookingChannel = new NotificationChannel(
                    MyFirebaseMessagingService.CHANNEL_ID_BOOKING,
                    "Reservations",
                    NotificationManager.IMPORTANCE_HIGH
            );
            bookingChannel.setDescription("New booking alerts");
            bookingChannel.setSound(defaultSoundUri, audioAttributes);
            bookingChannel.enableLights(true);
            bookingChannel.enableVibration(true);

            // Chat Channel
            NotificationChannel chatChannel = new NotificationChannel(
                    MyFirebaseMessagingService.CHANNEL_ID_CHAT,
                    "Messages",
                    NotificationManager.IMPORTANCE_HIGH
            );
            chatChannel.setDescription("New message alerts");
            chatChannel.setSound(defaultSoundUri, audioAttributes);

            manager.createNotificationChannel(bookingChannel);
            manager.createNotificationChannel(chatChannel);
        }
    }
}
