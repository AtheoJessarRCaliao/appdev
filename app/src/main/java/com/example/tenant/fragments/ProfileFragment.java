package com.example.tenant.fragments;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.cloudinary.android.MediaManager;
import com.cloudinary.android.callback.ErrorInfo;
import com.cloudinary.android.callback.UploadCallback;
import com.example.tenant.LoginActivity;
import com.example.tenant.R;
import com.example.tenant.models.User;
import com.example.tenant.utils.CloudinaryManager;
import com.example.tenant.utils.FirebaseConstants;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class ProfileFragment extends Fragment {

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private TextView tvName, tvEmail, tvPhone, tvAddress;
    private ImageView ivProfileImage;
    private User currentUser;
    
    private Uri selectedImageUri;
    private ImageView ivDialogProfile;

    private final ActivityResultLauncher<Intent> imagePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    selectedImageUri = result.getData().getData();
                    if (ivDialogProfile != null && selectedImageUri != null) {
                        Glide.with(this).load(selectedImageUri).circleCrop().into(ivDialogProfile);
                    }
                }
            }
    );

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        tvName = view.findViewById(R.id.tvProfileName);
        tvEmail = view.findViewById(R.id.tvProfileEmail);
        tvPhone = view.findViewById(R.id.tvProfilePhone);
        tvAddress = view.findViewById(R.id.tvProfileAddress);
        ivProfileImage = view.findViewById(R.id.ivProfileImage);

        fetchUserProfile();
        setupClickListeners(view);

        return view;
    }

    private void fetchUserProfile() {
        String uid = mAuth.getUid();
        if (uid == null) return;

        db.collection(FirebaseConstants.COL_USERS).document(uid)
                .addSnapshotListener((value, error) -> {
                    if (value != null && value.exists()) {
                        currentUser = value.toObject(User.class);
                        if (currentUser != null && isAdded()) {
                            tvName.setText(currentUser.getFullName());
                            tvEmail.setText(currentUser.getEmail());
                            
                            String phone = currentUser.getPhoneNumber();
                            tvPhone.setText(phone != null && !phone.isEmpty() ? phone : "Not set");
                            
                            String address = currentUser.getAddress();
                            tvAddress.setText(address != null && !address.isEmpty() ? address : "Not set");

                            String profileUrl = currentUser.getSafeProfileImageUrl();
                            if (profileUrl != null && !profileUrl.isEmpty()) {
                                Glide.with(this)
                                        .load(profileUrl)
                                        .placeholder(R.mipmap.ic_launcher)
                                        .circleCrop()
                                        .into(ivProfileImage);
                            }
                        }
                    }
                });
    }

    private void setupClickListeners(View v) {
        // Personal Information
        v.findViewById(R.id.btnPersonalInfo).setOnClickListener(view -> showEditProfileDialog());

        // Logout
        v.findViewById(R.id.btnLogout).setOnClickListener(view -> showLogoutDialog());
    }

    private void showEditProfileDialog() {
        if (currentUser == null) return;

        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_edit_profile, null);
        ivDialogProfile = dialogView.findViewById(R.id.ivEditProfileImage);
        TextInputEditText etName = dialogView.findViewById(R.id.etEditFullName);
        TextInputEditText etEmail = dialogView.findViewById(R.id.etEditEmail);
        TextInputEditText etPhone = dialogView.findViewById(R.id.etEditPhone);
        TextInputEditText etAddress = dialogView.findViewById(R.id.etEditAddress);
        View btnChangePhoto = dialogView.findViewById(R.id.btnChangePhoto);

        etName.setText(currentUser.getFullName());
        etEmail.setText(currentUser.getEmail());
        etPhone.setText(currentUser.getPhoneNumber());
        etAddress.setText(currentUser.getAddress());
        
        String profileUrl = currentUser.getSafeProfileImageUrl();
        if (profileUrl != null && !profileUrl.isEmpty()) {
            Glide.with(this).load(profileUrl).circleCrop().into(ivDialogProfile);
        }

        btnChangePhoto.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_PICK);
            intent.setType("image/*");
            imagePickerLauncher.launch(intent);
        });

        new MaterialAlertDialogBuilder(requireContext())
                .setView(dialogView)
                .setPositiveButton("Save Changes", (dialog, which) -> {
                    String newName = etName.getText().toString().trim();
                    String newPhone = etPhone.getText().toString().trim();
                    String newAddress = etAddress.getText().toString().trim();
                    
                    if (newName.isEmpty()) {
                        Toast.makeText(getContext(), "Name cannot be empty", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    updateProfile(newName, newPhone, newAddress);
                })
                .setNegativeButton("Cancel", (dialog, which) -> selectedImageUri = null)
                .show();
    }

    private void updateProfile(String newName, String newPhone, String newAddress) {
        if (selectedImageUri != null) {
            // Upload new image first
            MediaManager.get().upload(selectedImageUri)
                    .unsigned(CloudinaryManager.UPLOAD_PRESET)
                    .callback(new UploadCallback() {
                        @Override
                        public void onSuccess(String requestId, Map resultData) {
                            String imageUrl = (String) resultData.get("secure_url");
                            saveUserToFirestore(newName, newPhone, newAddress, imageUrl);
                        }
                        @Override public void onStart(String requestId) {}
                        @Override public void onProgress(String requestId, long bytes, long totalBytes) {}
                        @Override public void onError(String requestId, ErrorInfo error) {
                            Toast.makeText(getContext(), "Image upload failed: " + error.getDescription(), Toast.LENGTH_SHORT).show();
                            saveUserToFirestore(newName, newPhone, newAddress, null);
                        }
                        @Override public void onReschedule(String requestId, ErrorInfo error) {}
                    }).dispatch();
        } else {
            saveUserToFirestore(newName, newPhone, newAddress, null);
        }
    }

    private void saveUserToFirestore(String newName, String newPhone, String newAddress, String imageUrl) {
        String uid = mAuth.getUid();
        if (uid == null) return;

        Map<String, Object> updates = new HashMap<>();
        updates.put("fullName", newName);
        updates.put("phoneNumber", newPhone);
        updates.put("address", newAddress);
        if (imageUrl != null) {
            updates.put("profileImageUrl", imageUrl);
        }

        db.collection(FirebaseConstants.COL_USERS).document(uid)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(getContext(), "Profile updated successfully", Toast.LENGTH_SHORT).show();
                    selectedImageUri = null;
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(getContext(), "Error updating profile: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void showLogoutDialog() {
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_logout, null);
        
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setView(dialogView)
                .setCancelable(true)
                .create();

        // Remove default dialog background to allow custom rounded corners from the layout
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        dialogView.findViewById(R.id.btnConfirmLogout).setOnClickListener(v -> {
            mAuth.signOut();
            Intent intent = new Intent(getActivity(), LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            dialog.dismiss();
        });

        dialogView.findViewById(R.id.btnCancelLogout).setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }
}
