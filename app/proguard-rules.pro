# Mantener nombres de clases usadas por el sistema (servicios, receivers)
-keep class com.personal.tracker.** { *; }
-keepclassmembers class * extends android.app.Service { *; }
-keepclassmembers class * extends android.content.BroadcastReceiver { *; }