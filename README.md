<p align="center">
  <img src="google-play/grafico-destacado.png" alt="La Trabajadera: tu cuadrilla, bien igualada" width="820">
</p>

<p align="center">
  <b>La libreta del capataz, en el móvil.</b><br>
  Pasa lista, iguala la cuadrilla y organiza los relevos de tu paso sin papeles ni hojas sueltas.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-7.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android 7.0+">
  <img src="https://img.shields.io/badge/Java-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java">
  <img src="https://img.shields.io/badge/Firebase-FFCA28?style=for-the-badge&logo=firebase&logoColor=black" alt="Firebase">
  <img src="https://img.shields.io/badge/Material_Design-757575?style=for-the-badge&logo=materialdesign&logoColor=white" alt="Material Design">
  <img src="https://img.shields.io/badge/versión-2.1.0-6B1E2E?style=for-the-badge" alt="Versión 2.1.0">
</p>

---

## Para quién es

Para capataces y auxiliares de cuadrillas de costaleros, de Semana Santa y de glorias. Lo que antes iba en
una libreta (quién ha venido al ensayo, dónde va cada costalero según su altura, qué cuadrilla entra en cada
tramo) ahora está en el teléfono y se comparte con el resto del equipo al momento.

## Así se ve

| Tus pasos | Mapa de trabajaderas | Historial de ensayos | Relevos |
|:---:|:---:|:---:|:---:|
| <img src="google-play/capturas/1-pasos.png" width="200"> | <img src="google-play/capturas/2-mapa.png" width="200"> | <img src="google-play/capturas/3-historial.png" width="200"> | <img src="google-play/capturas/4-relevos.png" width="200"> |

| Pasar lista | Trabajo en equipo | Citación de ensayo | Día de salida |
|:---:|:---:|:---:|:---:|
| <img src="google-play/capturas/5-pasar-lista.png" width="200"> | <img src="google-play/capturas/6-compartir.png" width="200"> | <img src="docs/capturas/7-citacion.png" width="200"> | <img src="docs/capturas/8-dia-de-salida.png" width="200"> |

## Qué hace

**📋 Pasar lista en un momento.** Marca quién ha venido con un toque, busca a cualquiera por su nombre y la
app te dice cuántos faltan para llenar el paso. A quien falta le puedes avisar por WhatsApp o SMS con el
mensaje ya escrito.

**📐 Igualar la cuadrilla.** Mapa de trabajaderas con cada costalero en su sitio (patero, fijador, corriente o
costero). Se ordena por altura con un botón o a mano, y el mapa se envía como imagen por WhatsApp.

**📊 Historial de ensayos.** Cada ensayo queda guardado con la gente que vino. Asistencia y porcentaje de cada
costalero, y exportación a Excel.

**🔁 Relevos y día de salida.** Tramos del recorrido con su hora y su cuadrilla. En la calle, la pantalla dice
qué relevo toca ahora y cuál viene, y avisa unos minutos antes, también con el teléfono bloqueado.

**📣 Citaciones y recordatorios.** Citación del ensayo lista para mandar al grupo y recordatorio una hora antes
de cada ensayo, los días que elijas.

**👥 Trabajo en equipo.** Comparte un paso con tu segundo capataz o tus auxiliares con un código: todos ven la
misma lista y el mismo mapa en tiempo real.

**🗂️ Varias cuadrillas y varios pasos.** Misterio, palio o cristo, con las trabajaderas que necesites.
Importa la lista de costaleros desde un Excel o un CSV.

**🔒 Seguridad y privacidad.** Entrada con Google, bloqueo con huella o PIN, datos en la nube que recuperas
al cambiar de teléfono y borrado de la cuenta y de todos los datos desde Ajustes.
[Política de privacidad](https://pirer02.github.io/LaTrabajadera/privacidad.html).

## Descarga

Muy pronto en **Google Play**. Mientras tanto, las versiones oficiales están en
[Releases](https://github.com/pirer02/LaTrabajadera/releases).

## Cómo está hecha

- **Android nativo en Java**, con arquitectura MVVM: cada pantalla tiene su ViewModel y la lógica de
  negocio (reparto por alturas, validaciones, relevos, textos) vive en clases sin Android, probadas con
  pruebas unitarias.
- **Firebase**: Authentication (Google con Credential Manager), Cloud Firestore con modo sin conexión y
  reglas de seguridad propias (cada capataz solo accede a lo suyo y a lo que le comparten).
- **Material Design 3**, pantalla de bienvenida, bloqueo biométrico, notificaciones programadas y
  exportación a Excel y a imagen.
- **Monetización** con Google Play Billing (suscripción) y AdMob con consentimiento UMP.
- **Pruebas** unitarias e instrumentadas sobre datos ficticios: nunca tocan el Firebase real. Las capturas
  de esta página salen de un modo escaparate de las propias pruebas.

<details>
<summary><b>Detalles técnicos</b></summary>

### Organización del código

- `logica/`: reglas del reparto, validación y textos, sin Android.
- `datos/`: único sitio que habla con Firebase. `Dependencias` decide qué implementación se usa.
- `Inicio_Seguridad/`, `CrearPaso/`, `PasarLista/`, `Relevos/`, `Avisos/`, `Compartir/`, `Premium/`:
  pantallas, cada una con su ViewModel.
- `util/`: piezas comunes de interfaz.
- `firestore.rules`: cada capataz solo accede a lo suyo.

### Datos

Todo cuelga de `usuarios/{uid}/pasos/{paso}/cuadrillas/{cuadrilla}`:

- `costaleros/{id}`: nombre, altura, suplemento, puesto y si vino la última vez que se pasó lista.
- `ensayos/{aaaa-mm-dd}`: los que estaban ese día en la cuadrilla y cuáles vinieron.

### Pruebas

- `./gradlew testDebugUnitTest`: lógica.
- `./gradlew connectedDebugAndroidTest`: pantallas y Firestore sin conexión, con un móvil o emulador.

</details>

## Autor

**Pablo Gómez Merino**, técnico superior en Desarrollo de Aplicaciones Multiplataforma.
Diseño, app, backend y publicación: todo hecho por mí.

[Web](https://pirerapps.duckdns.org) ·
[LinkedIn](https://www.linkedin.com/in/pablo-g%C3%B3mez-merino-01aa82349) ·
[Más proyectos](https://github.com/pirer02)

## Licencia

© 2026 Pablo Gómez Merino. Todos los derechos reservados. El código se publica para que puedas verlo como
parte de mi portafolio; no se permite copiarlo, modificarlo ni redistribuirlo. Consulta [LICENSE](LICENSE).
