# Veerya Charya Production R8 / ProGuard Rules

# Preserve @Keep annotations and annotated classes/members
-keep class androidx.annotation.Keep
-keep @androidx.annotation.Keep class * { *; }
-keepclasseswithmembers class * {
    @androidx.annotation.Keep <methods>;
}
-keepclasseswithmembers class * {
    @androidx.annotation.Keep <fields>;
}

# Preserve Kotlin metadata, attributes, and generic signatures for reflection/serialization
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod, SourceFile, LineNumberTable
-keep class kotlin.Metadata { *; }

# Kotlinx Serialization
-keepattributes RuntimeVisibleAnnotations, AnnotationDefault
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep @kotlinx.serialization.Serializable class * { *; }
-keep,includedescriptorclasses class com.example.data.**$$serializer { *; }
-keep,includedescriptorclasses class com.example.ai.**$$serializer { *; }
-keepclassmembers class com.example.data.** {
    *** Companion;
}
-keepclassmembers class com.example.ai.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclasseswithmembers class com.example.ai.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Preserve Room entities, DAOs, and RoomDatabase implementations
-keep class com.example.data.train.** { *; }
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }

# Preserve Firestore POJOs & serialization / Gson models without stripping reflection fields
-keep class com.example.firebase.** { *; }
-keep class com.example.data.** { *; }
-keep class com.example.ai.** { *; }

# Firebase Auth, Firestore, Functions, Remote Config, App Check & Firebase AI Logic
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName <fields>;
    @com.google.firebase.firestore.PropertyName <methods>;
    @com.google.firebase.firestore.DocumentId <fields>;
    @com.google.firebase.firestore.ServerTimestamp <fields>;
}
-keep class com.google.firebase.firestore.** { *; }
-keep class com.google.firebase.auth.** { *; }
-keep class com.google.firebase.functions.** { *; }
-keep class com.google.firebase.remoteconfig.** { *; }
-keep class com.google.firebase.appcheck.** { *; }
-keep class com.google.firebase.ai.** { *; }
-dontwarn com.google.firebase.**
-dontwarn com.google.firebase.functions.**
-dontwarn com.google.android.gms.internal.recaptchabase.**

# AndroidX Health Connect & Jetpack Credentials
-keep class androidx.health.connect.** { *; }
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-keep class com.google.android.gms.auth.** { *; }
-dontwarn androidx.health.connect.**

# Google Play Billing & AdMob
-keep class com.android.billingclient.** { *; }
-keep class com.google.android.gms.ads.** { *; }
-dontwarn com.android.billingclient.**

# Gson compatibility (if transitively used by SDKs)
-keep class com.google.gson.** { *; }
-keep class * extends com.google.gson.TypeAdapter
-keep class * implements com.google.gson.TypeAdapterFactory
-keep class * implements com.google.gson.JsonSerializer
-keep class * implements com.google.gson.JsonDeserializer

# Defense-in-depth: strip android.util.Log calls in release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
}
