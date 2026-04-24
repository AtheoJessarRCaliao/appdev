plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.google.services)
}

android {
    namespace = "impastay.com"
    compileSdk = 36

    defaultConfig {
        applicationId = "impastay.com"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "META-INF/INDEX.LIST"
            merges += "META-INF/LICENSE"
            merges += "META-INF/LICENSE.txt"
            merges += "META-INF/NOTICE"
            merges += "META-INF/NOTICE.txt"
            merges += "META-INF/DEPENDENCIES"
        }
    }
}

// Force gRPC version to resolve conflict with Firestore
configurations.all {
    resolutionStrategy.eachDependency {
        if (requested.group == "io.grpc") {
            useVersion("1.62.2")
        }
    }
}

dependencies {
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.storage)
    implementation(libs.firebase.messaging)
    implementation(libs.play.services.auth)
    
    // Explicit gRPC for Android (needed by Firestore)
    implementation("io.grpc:grpc-android:1.62.2")
    
    // Google Location & Maps
    implementation(libs.play.services.location)
    implementation(libs.play.services.maps)
    implementation(libs.play.services.places)

    // Google Calendar API - Excluding conflicting dependencies
    implementation(libs.google.api.services.calendar) {
        exclude(group = "com.google.guava", module = "listenablefuture")
    }
    implementation(libs.google.auth.library.oauth2.http) {
        exclude(group = "com.google.guava", module = "listenablefuture")
    }
    implementation(libs.google.api.client.android) {
        exclude(group = "com.google.guava", module = "listenablefuture")
    }
    implementation(libs.google.api.client.gson) {
        exclude(group = "com.google.guava", module = "listenablefuture")
    }

    // Lottie & UI
    implementation(libs.lottie)
    implementation(libs.glide)
    annotationProcessor("com.github.bumptech.glide:compiler:4.16.0")

    implementation(libs.okhttp)
    implementation(libs.cloudinary)

    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    implementation(libs.material.calendarview)
    implementation(libs.mpandroidchart)

    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}
