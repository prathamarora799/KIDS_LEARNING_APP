plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.google.gms.google.services)
}

android {
    namespace = "com.pratham.final_prj"
    // corrected compileSdk declaration
    compileSdk = 36

    defaultConfig {
        applicationId = "com.pratham.final_prj"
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
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.gridlayout)
    implementation(libs.firebase.inappmessaging)
    implementation(libs.room.common.jvm)
    implementation(libs.work.runtime)
    implementation(libs.swiperefreshlayout)
    testImplementation(libs.junit)
    implementation ("androidx.room:room-runtime:2.5.2")
    annotationProcessor ("androidx.room:room-compiler:2.5.2")
    implementation ("androidx.lifecycle:lifecycle-livedata:2.6.1")
    implementation("com.google.guava:guava:31.1-android")
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)

    // --- Added dependencies ---
    // Firebase Storage (explicit version to match your setup)
    implementation ("com.google.firebase:firebase-storage:20.2.1")
    implementation ("com.cloudinary:cloudinary-android:1.30.0")
    {
    exclude(group ="com.cloudinary",module = "cloudinary-android-preprocess")
}


    implementation ("com.squareup.okhttp3:okhttp:4.10.0")

    // Glide image loading
    implementation ("com.github.bumptech.glide:glide:4.15.1")
    annotationProcessor ("com.github.bumptech.glide:compiler:4.15.1")
}
