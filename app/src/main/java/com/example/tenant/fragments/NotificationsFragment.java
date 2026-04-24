package com.example.tenant.fragments;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.tenant.R;
import com.example.tenant.adapters.NotificationAdapter;
import com.example.tenant.models.Notification;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class NotificationsFragment extends Fragment {

    private RecyclerView rvNotifications;
    private TextView tvEmptyNotifications;
    private FirebaseFirestore db;
    private ListenerRegistration notificationsListener;
    private NotificationAdapter adapter;
    private List<Notification> notificationList = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_notifications, container, false);

        db = FirebaseFirestore.getInstance();
        rvNotifications = view.findViewById(R.id.rvNotifications);
        tvEmptyNotifications = view.findViewById(R.id.tvEmptyNotifications);

        rvNotifications.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new NotificationAdapter(notificationList);
        rvNotifications.setAdapter(adapter);

        startNotificationsListener();

        return view;
    }

    private void startNotificationsListener() {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid != null) {
            notificationsListener = db.collection("notifications")
                    .whereEqualTo("receiverId", uid)
                    .orderBy("timestamp", Query.Direction.DESCENDING)
                    .addSnapshotListener((value, error) -> {
                        if (error != null) {
                            Log.e("Notifications", "Error listening for notifications", error);
                            return;
                        }

                        if (value != null) {
                            notificationList.clear();
                            for (DocumentSnapshot doc : value.getDocuments()) {
                                Notification n = doc.toObject(Notification.class);
                                if (n != null) {
                                    n.setNotificationId(doc.getId());
                                    notificationList.add(n);
                                }
                            }
                            adapter.notifyDataSetChanged();
                            tvEmptyNotifications.setVisibility(notificationList.isEmpty() ? View.VISIBLE : View.GONE);
                            
                            // Optionally mark as read when viewed on this page
                            for (DocumentSnapshot doc : value.getDocuments()) {
                                if (Boolean.FALSE.equals(doc.getBoolean("read"))) {
                                    doc.getReference().update("read", true);
                                }
                            }
                        }
                    });
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (notificationsListener != null) {
            notificationsListener.remove();
        }
    }
}
