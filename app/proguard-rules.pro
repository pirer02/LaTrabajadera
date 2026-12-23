# Conserva los números de línea para poder leer los informes de fallos
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Credential Manager carga su proveedor de Google Play por nombre
-if class androidx.credentials.CredentialManager
-keep class androidx.credentials.playservices.** { *; }

# Android guarda por su nombre las pantallas abiertas y lo que hay a medias en ellas. Si el nombre
# cambiara al actualizar la app, al volver a abrirla se cerraría sola.
-keepnames class * extends androidx.fragment.app.Fragment
-keep class com.example.trabajadera.** implements java.io.Serializable { *; }

# La versión publicada no escribe trazas de depuración
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
