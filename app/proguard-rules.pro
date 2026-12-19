# Reglas ProGuard / R8 para El Urbano

# Mantener modelos de datos propios
-keep class com.elurbano.app.model.** { *; }
-keep class com.elurbano.app.data.LiveReportPayload { *; }

# OSMDroid
-keep class org.osmdroid.** { *; }
-dontwarn org.osmdroid.**

# Eliminar trazas de Log.d / Log.v en builds de producción (SECURITY_POLICY)
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
