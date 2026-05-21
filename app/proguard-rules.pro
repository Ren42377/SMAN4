# Project-specific ProGuard rules can be added here.

# Keep LicenseChecker (berisi logika lisensi + obfuscation)
-keep class com.innerhold.app.LicenseChecker { *; }
-keep class com.innerhold.app.LicenseChecker$OnLicenseResult { *; }

# AndroidX Security (jika digunakan nanti)
-keep class androidx.security.crypto.** { *; }

# Jangan strip Log calls di release (opsional â€” uncomment kalau mau strip)
# -assumenosideeffects class android.util.Log {
#     public static int d(...);
#     public static int v(...);
#     public static int i(...);
# }
