# La Trabajadera

App Android para capataces: pasos, cuadrillas, asistencia a los ensayos, con su historial, y reparto
de los costaleros bajo las trabajaderas. Android 6.0 o superior, con Firebase (Authentication y
Firestore).

## Puesta en marcha

1. Descarga `google-services.json` de la consola de Firebase y ponlo en `app/`. No se sube a git.
2. Publica las reglas de seguridad: `firebase deploy --only firestore:rules`
3. Para entrar con Google, añade en Firebase (Configuración del proyecto → Tus apps) las huellas
   SHA-1 y SHA-256 que muestra `./gradlew signingReport` y vuelve a descargar `google-services.json`.

## Cómo está organizado

- `logica/`: reglas del reparto, validación y textos, sin Android.
- `datos/`: único sitio que habla con Firebase. `Dependencias` decide qué implementación se usa.
- `Inicio_Seguridad/`, `CrearPaso/`, `PasarLista/`: pantallas, cada una con su ViewModel.
- `util/`: piezas comunes de interfaz.
- `firestore.rules`: cada capataz solo accede a lo suyo.

## Datos

Todo cuelga de `usuarios/{uid}/pasos/{paso}/cuadrillas/{cuadrilla}`:

- `costaleros/{id}`: nombre, altura, suplemento, puesto y si vino la última vez que se pasó lista.
- `ensayos/{aaaa-mm-dd}`: los que estaban ese día en la cuadrilla y cuáles vinieron. Hay uno como mucho
  por día; se apunta solo al guardar la lista.

## Pruebas

- `./gradlew testDebugUnitTest`: lógica.
- `./gradlew connectedDebugAndroidTest`: pantallas y Firestore sin conexión, con un móvil o emulador
  conectado. Usan datos ficticios: nunca tocan el Firebase real.
