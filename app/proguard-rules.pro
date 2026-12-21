# Reglas ProGuard / R8 para El Urbano

# Mantener modelos de datos propios
-keep class com.elurbano.app.model.** { *; }
-keep class com.elurbano.app.data.LiveReportPayload { *; }
-keep class com.elurbano.app.data.local.** { *; }

# OSMDroid
-keep class org.osmdroid.** { *; }
-dontwarn org.osmdroid.**

# Firebase / Firestore
-keep class com.google.firebase.** { *; }
-keep class com.google.firestore.** { *; }
-dontwarn com.google.firebase.**

# Eliminar trazas de Log.d / Log.v en builds de producción (SECURITY_POLICY)
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
