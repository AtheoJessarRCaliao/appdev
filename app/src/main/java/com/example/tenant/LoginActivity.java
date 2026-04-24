package com.example.tenant;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.tenant.models.User;
import com.example.tenant.utils.FirebaseConstants;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.firestore.FirebaseFirestore;

public class LoginActivity extends AppCompatActivity {

    private static final String TAG = "LoginActivity";
    private TextInputEditText etEmail, etPassword;
    private Button btnLogin, btnGoogleSignIn;
    private TextView tvRegister, tvForgotPassword;
    private ProgressBar progressBar;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private GoogleSignInClient mGoogleSignInClient;

    private final ActivityResultLauncher<Intent> googleSignInLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                Log.d(TAG, "ActivityResult received. ResultCode: " + result.getResultCode());
                
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(result.getData());
                    try {
                        GoogleSignInAccount account = task.getResult(ApiException.class);
                        if (account != null) {
                            Log.d(TAG, "Google Sign-In successful. ID Token: " + (account.getIdToken() != null ? "Present" : "NULL"));
                            firebaseAuthWithGoogle(account.getIdToken());
                        } else {
                            setLoading(false);
                            Toast.makeText(this, "Google account data is null", Toast.LENGTH_SHORT).show();
                        }
                    } catch (ApiException e) {
                        setLoading(false);
                        Log.e(TAG, "Google sign in failed. Status Code: " + e.getStatusCode(), e);
                        
                        String message = "Sign in failed.";
                        if (e.getStatusCode() == 10) {
                            message = "Developer Error (10): Verify your SHA-1 and Web Client ID in Firebase.";
                        } else if (e.getStatusCode() == 7) {
                            message = "Network error. Please check your connection.";
                        } else if (e.getStatusCode() == 12500) {
                            message = "Sign-in configuration error (12500).";
                        }
                        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                    }
                } else {
                    setLoading(false);
                    if (result.getResultCode() == RESULT_CANCELED) {
                        Log.d(TAG, "Sign in cancelled by user");
                    } else {
                        Log.e(TAG, "Sign in failed with result code: " + result.getResultCode());
                    }
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        try {
            GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                    .requestIdToken(getString(R.string.default_web_client_id))
                    .requestEmail()
                    .build();
            mGoogleSignInClient = GoogleSignIn.getClient(this, gso);
        } catch (Exception e) {
            Log.e(TAG, "Failed to initialize Google Sign In", e);
            Toast.makeText(this, "Error initializing Google Sign In", Toast.LENGTH_SHORT).show();
        }

        if (mAuth.getCurrentUser() != null) {
            navigateToMain();
        }

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        btnGoogleSignIn = findViewById(R.id.btnGoogleSignIn);
        tvRegister = findViewById(R.id.tvRegister);
        tvForgotPassword = findViewById(R.id.tvForgotPassword);
        progressBar = findViewById(R.id.progressBar);

        btnLogin.setOnClickListener(v -> loginUser());
        btnGoogleSignIn.setOnClickListener(v -> {
            setLoading(true);
            mGoogleSignInClient.signOut().addOnCompleteListener(task -> {
                Intent signInIntent = mGoogleSignInClient.getSignInIntent();
                googleSignInLauncher.launch(signInIntent);
            });
        });
        
        tvRegister.setOnClickListener(v -> startActivity(new Intent(LoginActivity.this, RegisterActivity.class)));
        tvForgotPassword.setOnClickListener(v -> showForgotPasswordDialog());
    }

    private void showForgotPasswordDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_forgot_password, null);
        TextInputEditText etResetEmail = view.findViewById(R.id.etResetEmail);

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle("Forgot Password")
                .setMessage("Enter your email address to receive a password reset link.")
                .setView(view)
                .setPositiveButton("Send", null) // Set to null to override click behavior
                .setNegativeButton("Cancel", (d, which) -> d.dismiss())
                .create();

        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String email = etResetEmail.getText().toString().trim();
            if (TextUtils.isEmpty(email)) {
                etResetEmail.setError("Email is required");
                return;
            }

            mAuth.sendPasswordResetEmail(email)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            Toast.makeText(LoginActivity.this, "Reset link sent to your email", Toast.LENGTH_LONG).show();
                            dialog.dismiss();
                        } else {
                            Toast.makeText(LoginActivity.this, "Error: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
        });
    }

    private void navigateToMain() {
        Intent intent = new Intent(LoginActivity.this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void setLoading(boolean isLoading) {
        if (isLoading) {
            progressBar.setVisibility(View.VISIBLE);
            btnLogin.setText("");
            btnLogin.setEnabled(false);
            btnGoogleSignIn.setEnabled(false);
        } else {
            progressBar.setVisibility(View.GONE);
            btnLogin.setText("Sign In");
            btnLogin.setEnabled(true);
            btnGoogleSignIn.setEnabled(true);
        }
    }

    private void firebaseAuthWithGoogle(String idToken) {
        if (idToken == null) {
            setLoading(false);
            Toast.makeText(this, "Invalid ID Token", Toast.LENGTH_SHORT).show();
            return;
        }
        
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        mAuth.signInWithCredential(credential)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        if (user != null) {
                            checkAndCreateUser(user);
                        }
                    } else {
                        setLoading(false);
                        Log.e(TAG, "Firebase auth with Google failed", task.getException());
                        Toast.makeText(LoginActivity.this, "Firebase Auth Failed: " + (task.getException() != null ? task.getException().getMessage() : "Unknown"), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void checkAndCreateUser(FirebaseUser firebaseUser) {
        db.collection(FirebaseConstants.COL_USERS).document(firebaseUser.getUid()).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        User user = documentSnapshot.toObject(User.class);
                        if (user != null && FirebaseConstants.ROLE_TENANT.equals(user.getRole())) {
                            navigateToMain();
                        } else {
                            String role = (user != null) ? user.getRole() : "None";
                            mAuth.signOut();
                            mGoogleSignInClient.signOut();
                            setLoading(false);
                            Toast.makeText(LoginActivity.this, "Access denied. Role: " + role, Toast.LENGTH_LONG).show();
                        }
                    } else {
                        User newUser = new User();
                        newUser.setUid(firebaseUser.getUid());
                        newUser.setFullName(firebaseUser.getDisplayName());
                        newUser.setEmail(firebaseUser.getEmail());
                        newUser.setRole(FirebaseConstants.ROLE_TENANT);
                        newUser.setActive(true);
                        
                        db.collection(FirebaseConstants.COL_USERS).document(firebaseUser.getUid())
                                .set(newUser)
                                .addOnSuccessListener(aVoid -> navigateToMain())
                                .addOnFailureListener(e -> {
                                    setLoading(false);
                                    Log.e(TAG, "Error creating user in Firestore", e);
                                    Toast.makeText(LoginActivity.this, "Error creating user profile", Toast.LENGTH_SHORT).show();
                                });
                    }
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    Log.e(TAG, "Firestore error during check", e);
                    Toast.makeText(LoginActivity.this, "Firestore error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void loginUser() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (TextUtils.isEmpty(email)) {
            etEmail.setError("Email is required");
            return;
        }
        if (TextUtils.isEmpty(password)) {
            etPassword.setError("Password is required");
            return;
        }

        setLoading(true);

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        checkUserRole(mAuth.getCurrentUser().getUid());
                    } else {
                        setLoading(false);
                        Toast.makeText(LoginActivity.this, "Login failed: " + (task.getException() != null ? task.getException().getMessage() : "Unknown"), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void checkUserRole(String uid) {
        db.collection(FirebaseConstants.COL_USERS).document(uid).get()
                .addOnSuccessListener(documentSnapshot -> {
                    User user = documentSnapshot.toObject(User.class);
                    if (user != null && FirebaseConstants.ROLE_TENANT.equals(user.getRole())) {
                        navigateToMain();
                    } else {
                        mAuth.signOut();
                        setLoading(false);
                        Toast.makeText(LoginActivity.this, "Access denied. Not a Tenant account.", Toast.LENGTH_LONG).show();
                    }
                })
                .addOnFailureListener(e -> {
                    mAuth.signOut();
                    setLoading(false);
                    Toast.makeText(LoginActivity.this, "Role check failed", Toast.LENGTH_SHORT).show();
                });
    }
}
