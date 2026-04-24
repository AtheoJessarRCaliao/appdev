package com.example.tenant.utils;

import android.content.Context;
import com.cloudinary.android.MediaManager;
import java.util.HashMap;
import java.util.Map;

public class CloudinaryManager {

    private static boolean isInitialized = false;
    // IMPORTANT: Ensure this preset is set to 'Unsigned' in your Cloudinary Dashboard
    public static final String UPLOAD_PRESET = "impastay_preset";

    public static void init(Context context) {
        if (!isInitialized) {
            Map<String, String> config = new HashMap<>();
            config.put("cloud_name", "dvhbvzjbe"); 
            config.put("api_key", "119757822766646");
            MediaManager.init(context, config);
            isInitialized = true;
        }
    }
}
