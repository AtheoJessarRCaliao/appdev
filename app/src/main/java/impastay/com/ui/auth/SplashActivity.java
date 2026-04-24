package impastay.com.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import impastay.com.MainActivity;
import impastay.com.R;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // Find views for animation
        View logoContainer = findViewById(R.id.llLogoContainer);
        View progressBar = findViewById(R.id.progressBar);

        // Initial state
        logoContainer.setAlpha(0f);
        logoContainer.setScaleX(0.8f);
        logoContainer.setScaleY(0.8f);
        progressBar.setAlpha(0f);

        // Animate logo container: Fade in and Scale up
        logoContainer.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(1000)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();

        // Fade in progress bar after a short delay
        progressBar.animate()
                .alpha(1f)
                .setStartDelay(500)
                .setDuration(500)
                .start();

        // Delay for transition
        new Handler().postDelayed(() -> {
            if (FirebaseAuth.getInstance().getCurrentUser() != null) {
                // User is already logged in, go to Dashboard
                startActivity(new Intent(SplashActivity.this, MainActivity.class));
            } else {
                // No user logged in, go to Login
                startActivity(new Intent(SplashActivity.this, LoginActivity.class));
            }
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            finish();
        }, 2500);
    }
}
