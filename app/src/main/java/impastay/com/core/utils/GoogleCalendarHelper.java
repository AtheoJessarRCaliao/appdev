package impastay.com.core.utils;

import android.content.Context;
import android.util.Log;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.client.util.DateTime;
import com.google.api.services.calendar.Calendar;
import com.google.api.services.calendar.CalendarScopes;
import com.google.api.services.calendar.model.Event;
import com.google.api.services.calendar.model.EventDateTime;
import impastay.com.core.models.Booking;
import java.util.Collections;

public class GoogleCalendarHelper {
    private static final String TAG = "GoogleCalendarHelper";

    public interface CalendarCallback {
        void onSuccess();
        void onError(Exception e);
    }

    public static void syncBookingToCalendar(Context context, Booking booking, CalendarCallback callback) {
        GoogleSignInAccount account = GoogleSignIn.getLastSignedInAccount(context);
        if (account == null) {
            callback.onError(new Exception("User not signed in with Google"));
            return;
        }

        GoogleAccountCredential credential = GoogleAccountCredential.usingOAuth2(
                context, Collections.singleton(CalendarScopes.CALENDAR_EVENTS));
        credential.setSelectedAccount(account.getAccount());

        Calendar service = new Calendar.Builder(
                new NetHttpTransport(),
                GsonFactory.getDefaultInstance(),
                credential)
                .setApplicationName("ImpaStay")
                .build();

        new Thread(() -> {
            try {
                Event event = new Event()
                        .setSummary("Booking: " + booking.getResolvedGuestName())
                        .setLocation(booking.unitTitle)
                        .setDescription("Unit: " + booking.unitTitle + "\nAmount: " + booking.getResolvedAmount());

                DateTime startDateTime = new DateTime(booking.getResolvedStartDate());
                EventDateTime start = new EventDateTime()
                        .setDateTime(startDateTime)
                        .setTimeZone("Asia/Manila");
                event.setStart(start);

                DateTime endDateTime = new DateTime(booking.getResolvedEndDate());
                EventDateTime end = new EventDateTime()
                        .setDateTime(endDateTime)
                        .setTimeZone("Asia/Manila");
                event.setEnd(end);

                service.events().insert("primary", event).execute();
                if (callback != null) callback.onSuccess();
            } catch (Exception e) {
                Log.e(TAG, "Error syncing to calendar", e);
                if (callback != null) callback.onError(e);
            }
        }).start();
    }
}
