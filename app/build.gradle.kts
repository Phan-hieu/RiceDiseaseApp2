plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("kotlin-kapt")
}

android {
    namespace = "com.example.ricediseaseapp2"
    compileSdk = 34 // Android 14

    defaultConfig {
        applicationId = "com.example.ricediseaseapp2"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Không nén model TFLite
    aaptOptions {
        noCompress.add("tflite")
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
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
    kotlinOptions {
        jvmTarget = "1.8"
    }
}

dependencies {
    // --- 1. CÁC THƯ VIỆN CƠ BẢN (Dùng phiên bản mới hỗ trợ SDK 34) ---
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("com.google.android.material:material:1.11.0")
    implementation("androidx.activity:activity-ktx:1.8.2")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")

    // --- 2. XỬ LÝ ẢNH (Zoom) ---
    implementation("com.github.chrisbanes:PhotoView:2.3.0")

    // --- 3. GOOGLE GEMINI (AI Chatbot) ---
    // Sử dụng phiên bản ổn định, tránh xung đột Guava
    implementation("com.google.ai.client.generativeai:generativeai:0.9.0")

    // --- 4. TENSORFLOW LITE (AI Offline) ---
    implementation("org.tensorflow:tensorflow-lite:2.16.1")
    implementation("org.tensorflow:tensorflow-lite-gpu:2.16.1")
    implementation("org.tensorflow:tensorflow-lite-metadata:0.4.4")
    // Exclude module cũ để tránh lỗi duplicate classes
    implementation("org.tensorflow:tensorflow-lite-support:0.4.4") {
        exclude(group = "org.tensorflow", module = "tensorflow-lite")
        exclude(group = "org.tensorflow", module = "tensorflow-lite-api")
    }


    // --- 5. VIÊN ĐẠN BẠC (Sửa lỗi xung đột thư viện Guava) ---
    // Dòng này cực quan trọng để Gemini và TFLite sống chung hòa bình
    implementation("com.google.guava:listenablefuture:9999.0-empty-to-avoid-conflict-with-guava")
    implementation("com.google.guava:guava:31.1-android")

    // --- 6. XỬ LÝ LUỒNG (Coroutines) ---
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")

    // Testing
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
    implementation("io.noties.markwon:core:4.6.2")


    val room_version = "2.6.1"
    implementation("androidx.room:room-runtime:$room_version")
    implementation("androidx.room:room-ktx:$room_version") // Hỗ trợ Kotlin Coroutines
     kapt("androidx.room:room-compiler:$room_version") // Trình biên dịch


}