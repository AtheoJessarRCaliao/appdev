package com.example.tenant.fragments;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.cloudinary.android.MediaManager;
import com.cloudinary.android.callback.ErrorInfo;
import com.cloudinary.android.callback.UploadCallback;
import com.example.tenant.R;
import com.example.tenant.utils.CloudinaryManager;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class MaintenanceFragment extends Fragment {

    private AutoCompleteTextView spinnerCategory;
    private TextInputEditText etDescription;
    private RelativeLayout layoutAttachPhoto;
    private ImageView ivSelectedPhoto;
    private LinearLayout layoutPlaceholder;
    private MaterialButton btnSubmitRequest;
    
    private Uri selectedImageUri;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_maintenance, container, false);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        spinnerCategory = view.findViewById(R.id.spinnerCategory);
        etDescription = view.findViewById(R.id.etDescription);
        layoutAttachPhoto = view.findViewById(R.id.layoutAttachPhoto);
        ivSelectedPhoto = view.findViewById(R.id.ivSelectedPhoto);
        layoutPlaceholder = view.findViewById(R.id.layoutPlaceholder);
        btnSubmitRequest = view.findViewById(R.id.btnSubmitRequest);

        setupCategorySpinner();
        
        layoutAttachPhoto.setOnClickListener(v -> pickImage());
        btnSubmitRequest.setOnClickListener(v -> uploadAndSubmit());

        return view;
    }

    private void setupCategorySpinner() {
        String[] categories = {"Plumbing", "Electrical", "Appliance", "HVAC", "Structural", "Other"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_list_item_1, categories);
        spinnerCategory.setAdapter(adapter);
    }

    private final ActivityResultLauncher<Intent> imagePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    selectedImageUri = result.getData().getData();
                    ivSelectedPhoto.setImageURI(selectedImageUri);
                    ivSelectedPhoto.setVisibility(View.VISIBLE);
                    layoutPlaceholder.setVisibility(View.GONE);
                }
            }
    );

    private void pickImage() {
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setType("image/*");
        imagePickerLauncher.launch(intent);
    }

    private void uploadAndSubmit() {
        String category = spinnerCategory.getText().toString();
        String description = etDescription.getText().toString();

        if (category.isEmpty() || description.isEmpty()) {
            Toast.makeText(getContext(), "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        btnSubmitRequest.setEnabled(false);
        btnSubmitRequest.setText("Uploading...");

        if (selectedImageUri != null) {
            // Upload to Cloudinary using the preset
            MediaManager.get().upload(selectedImageUri)
                    .unsigned(CloudinaryManager.UPLOAD_PRESET)
                    .callback(new UploadCallback() {
                        @Override
                        public void onStart(String requestId) {}

                        @Override
                        public void onProgress(String requestId, long bytes, long totalBytes) {}

                        @Override
                        public void onSuccess(String requestId, Map resultData) {
                            String imageUrl = (String) resultData.get("secure_url");
                            saveRequestToFirestore(category, description, imageUrl);
                        }

                        @Override
                        public void onError(String requestId, ErrorInfo error) {
                            btnSubmitRequest.setEnabled(true);
                            btnSubmitRequest.setText("Submit Request");
                            Toast.makeText(getContext(), "Upload failed: " + error.getDescription(), Toast.LENGTH_SHORT).show();
                        }

                        @Override
                        public void onReschedule(String requestId, ErrorInfo error) {}
                    }).dispatch();
        } else {
            saveRequestToFirestore(category, description, null);
        }
    }

    private void saveRequestToFirestore(String category, String description, String imageUrl) {
        Map<String, Object> request = new HashMap<>();
        request.put("tenantId", mAuth.getUid());
        request.put("category", category);
        request.put("description", description);
        request.put("imageUrl", imageUrl);
        request.put("status", "OPEN");
        request.put("timestamp", com.google.firebase.Timestamp.now());

        db.collection("maintenance_requests")
                .add(request)
                .addOnSuccessListener(documentReference -> {
                    Toast.makeText(getContext(), "Request submitted successfully!", Toast.LENGTH_SHORT).show();
                    resetForm();
                })
                .addOnFailureListener(e -> {
                    btnSubmitRequest.setEnabled(true);
                    btnSubmitRequest.setText("Submit Request");
                    Toast.makeText(getContext(), "Error saving request", Toast.LENGTH_SHORT).show();
                });
    }

    private void resetForm() {
        spinnerCategory.setText("");
        etDescription.setText("");
        ivSelectedPhoto.setVisibility(View.GONE);
        layoutPlaceholder.setVisibility(View.VISIBLE);
        selectedImageUri = null;
        btnSubmitRequest.setEnabled(true);
        btnSubmitRequest.setText("Submit Request");
    }
}
