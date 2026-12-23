# Formulario «Seguridad de los datos» de Play Console

Respuestas según lo que hace la versión 2.1.0 (con anuncios de AdMob y la suscripción Premium de Google Play).
Fuente para los anuncios: https://developers.google.com/admob/android/privacy/play-data-disclosure

## Recogida y seguridad

- ¿Recoge o comparte la aplicación alguno de los tipos de datos de usuario requeridos? **Sí**
- ¿Se cifran en tránsito todos los datos recogidos? **Sí**
- ¿Ofreces una forma de solicitar que se eliminen los datos? **Sí** (en la app: Ajustes › Eliminar la cuenta; y en la web: la sección «Cómo borrar tu cuenta» de la política de privacidad)

## Tipos de datos

| Tipo | Recogido | Compartido | Obligatorio | Para qué |
|---|---|---|---|---|
| Información personal › Nombre | Sí | No | Sí | Funciones de la aplicación, gestión de la cuenta |
| Información personal › Dirección de correo | Sí | No | Sí | Gestión de la cuenta |
| Información personal › ID de usuario | Sí | No | Sí | Funciones de la aplicación, gestión de la cuenta |
| Información personal › Otra información (costaleros, su altura y su teléfono) | Sí | No | Sí | Funciones de la aplicación |
| Ubicación › Ubicación aproximada (por la IP, solo AdMob) | Sí | Sí | Sí | Publicidad o marketing, Prevención de fraude |
| Actividad en la aplicación › Interacciones con la aplicación | Sí | Sí | Sí | Analíticas, Publicidad o marketing (AdMob: toques en los anuncios) |
| Información y rendimiento de la aplicación › Registros de fallos | Sí | Sí | Sí | Analíticas (AdMob) |
| Información y rendimiento de la aplicación › Diagnóstico | Sí | Sí | Sí | Analíticas (AdMob) |
| Identificadores de dispositivo u otros | Sí | Sí | Sí | Analíticas, Publicidad o marketing, Prevención de fraude (ID de instalación de Firebase y, en los anuncios, ID de publicidad) |

Ninguno es efímero.

Lo de AdMob cuenta como **compartido** (Google lo usa para sus anuncios). Firebase y el inicio de sesión con Google actúan como proveedores del servicio, y lo que comparte el usuario con un código lo decide él: Google no lo cuenta como compartir.

**Historial de compras:** No. El pago lo hace Google Play y la app no envía nada de la compra a sus servidores; solo guarda en el teléfono si hay Premium. Si Play Console te pide declararlo, márcalo como recogido, no compartido, para «Funciones de la aplicación».

## Otras declaraciones

- **Anuncios:** Sí, contiene anuncios.
- **ID de publicidad:** Sí. Uso: Publicidad o marketing (solo AdMob; las estadísticas no lo usan).
- **Público objetivo:** mayores de 18 años (no es una app para niños; con anuncios, Google pide que no lo sea).
- **Compras en la aplicación:** Sí (suscripción Premium).
- **Acceso a la aplicación:** hace falta iniciar sesión. Da a Google una cuenta de pruebas de Google, o explica que se entra con cualquier cuenta de Google.
- **Aplicación de noticias / sanitaria / financiera:** No.
- **Permisos sensibles:** alarmas exactas (`SCHEDULE_EXACT_ALARM`) para los avisos de relevo del día de salida, que el usuario activa él mismo; notificaciones y arranque del teléfono para el recordatorio de ensayo. La app no usa `USE_EXACT_ALARM` (el permiso reservado a despertadores y calendarios), así que no hace falta la declaración de alarmas exactas; si Play Console la pidiera, la razón es «avisos programados por el usuario a una hora concreta» (la app funciona sin ellas, con avisos menos precisos).
