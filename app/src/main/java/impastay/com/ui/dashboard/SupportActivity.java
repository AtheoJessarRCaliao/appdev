package impastay.com.ui.dashboard;

import android.os.Bundle;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import impastay.com.R;

public class SupportActivity extends AppCompatActivity {
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_support);
        
        findViewById(R.id.toolbar).setOnClickListener(v -> finish());
    }
}
