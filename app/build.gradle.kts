plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.google.services)
}

android {
    namespace = "com.example"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.aistudio.veeryacharya.kvnrqt"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        // Distribution channel switch: pass -Pdistribution=playStore for Google Play builds
        // or omit / pass -Pdistribution=direct for Indus Appstore, Samsung Galaxy Store & direct APK.
        val distributionChannel = (project.findProperty("distribution") as? String ?: "direct").trim()
        val isPlayStoreDistribution = distributionChannel.equals("playStore", ignoreCase = true)

        buildConfigField("String", "DISTRIBUTION_CHANNEL", "\"${if (isPlayStoreDistribution) "playStore" else "direct"}\"")
        buildConfigField("boolean", "DIRECT_CHECKOUT_ENABLED", (!isPlayStoreDistribution).toString())
        buildConfigField("boolean", "PLAY_BILLING_ENABLED", isPlayStoreDistribution.toString())
        buildConfigField("String", "DIRECT_UPI_ID", "\"\"")
        buildConfigField("String", "DIRECT_MERCHANT_NAME", "\"Veerya Charya\"")
        buildConfigField("String", "RAZORPAY_MONTHLY_URL", "\"https://rzp.io/rzp/fkmOtGYc\"")
        buildConfigField("String", "RAZORPAY_ANNUAL_URL", "\"https://rzp.io/rzp/LHOBXBWY\"")
        buildConfigField("String", "RAZORPAY_LIFETIME_URL", "\"https://rzp.io/rzp/8I3nFjCs\"")
    }

    signingConfigs {
        create("debugConfig") {
            storeFile = file("${rootDir}/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            buildConfigField("boolean", "ALLOW_DEV_PRO_PREVIEW", "false")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("debugConfig")
        }
        debug {
            buildConfigField("boolean", "ALLOW_DEV_PRO_PREVIEW", "true")
            signingConfig = signingConfigs.getByName("debugConfig")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

configurations.all {
    resolutionStrategy {
        force("com.google.firebase:firebase-auth:24.0.1")
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material3.window.size)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services)
    implementation(libs.androidx.health.connect)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.google.play.billing.ktx)
    implementation(libs.google.play.services.ads)
    implementation(libs.googleid)
    implementation(libs.kotlinx.serialization.json)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.ai)
    implementation(libs.firebase.auth)
    implementation(libs.firebase.config)
    implementation(libs.firebase.firestore)
    // implementation(libs.firebase.functions) // Unused after Spark-compatible Razorpay trial migration
    implementation(libs.firebase.appcheck.recaptcha)
    implementation(libs.firebase.appcheck.debug)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
