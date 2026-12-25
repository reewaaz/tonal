# Tonal keeps widget receivers and model classes reachable from the manifest.
-keep class com.reewaaz.tonal.widget.** { *; }
-keep class com.reewaaz.tonal.data.** { *; }
-dontwarn org.jetbrains.annotations.**
