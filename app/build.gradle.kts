import java.util.Properties
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.google.services)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.example"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.aistudio.veeryacharya.kvnrqt"
        minSdk = 24
        targetSdk = 36
        versionCode = 2
        versionName = "1.0.1"

        // Distribution channel switch: pass -Pdistribution=playStore for Google Play builds
        // or omit / pass -Pdistribution=direct for Indus Appstore, Samsung Galaxy Store & direct APK.
        val distributionChannel = (project.findProperty("distribution") as? String ?: "direct").trim()
        val isPlayStoreDistribution = distributionChannel.equals("playStore", ignoreCase = true)

        val localProps = Properties().apply {
            val f = rootProject.file("local.properties")
            if (f.exists()) f.inputStream().use { load(it) }
        }
        fun localProp(key: String): String =
            (localProps.getProperty(key) ?: "").trim().replace("\"", "\\\"")

        buildConfigField("String", "DISTRIBUTION_CHANNEL", "\"${if (isPlayStoreDistribution) "playStore" else "direct"}\"")
        buildConfigField("boolean", "DIRECT_CHECKOUT_ENABLED", (!isPlayStoreDistribution).toString())
        buildConfigField("boolean", "PLAY_BILLING_ENABLED", isPlayStoreDistribution.toString())
        buildConfigField("String", "DIRECT_UPI_ID", "\"${localProp("DIRECT_UPI_ID")}\"")
        buildConfigField("String", "DIRECT_MERCHANT_NAME", "\"Veerya Charya\"")
        buildConfigField("String", "RAZORPAY_MONTHLY_URL", "\"${localProp("RAZORPAY_MONTHLY_URL")}\"")
        buildConfigField("String", "RAZORPAY_ANNUAL_URL", "\"${localProp("RAZORPAY_ANNUAL_URL")}\"")
        buildConfigField("String", "RAZORPAY_LIFETIME_URL", "\"${localProp("RAZORPAY_LIFETIME_URL")}\"")
        buildConfigField("String", "RAZORPAY_TRIAL_7D_URL", "\"${localProp("RAZORPAY_TRIAL_7D_URL")}\"")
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
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("debugConfig")
        }
        debug {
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

    bundle {
        abi { enableSplit = false }
        density { enableSplit = false }
        language { enableSplit = false }
    }
}

configurations.all {
    resolutionStrategy {
        force("com.google.firebase:firebase-auth:24.0.1")
        force("com.google.firebase:firebase-analytics:22.4.0")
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
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.google.play.billing.ktx)
    // implementation(libs.google.play.services.ads) // Disabled for ad-free v1.0.0 launch; re-enable in v1.1
    implementation(libs.googleid)
    implementation(libs.kotlinx.serialization.json)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.ai)
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.auth)
    implementation(libs.firebase.config)
    implementation(libs.firebase.firestore)
    // implementation(libs.firebase.functions) // Unused after Spark-compatible Razorpay trial migration
    implementation(libs.firebase.appcheck.recaptcha)
    debugImplementation(libs.firebase.appcheck.debug)
    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
