# ProGuard / R8 rules for Dap Chieu
-keep class org.maplibre.** { *; }
-dontwarn org.maplibre.**
-keep class com.biek.cycling.service.** { *; }
-keep class com.biek.cycling.model.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
