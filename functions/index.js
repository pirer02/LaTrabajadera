/**
 * Cloud Functions del proyecto. Ahora mismo la app no necesita ninguna.
 *
 * Se retiró verificarCorreo: respondía a cualquiera, sin iniciar sesión, si un correo estaba
 * registrado. De las cuentas se encarga Firebase Authentication, que no da esa pista.
 */
const { setGlobalOptions } = require("firebase-functions/v2");

// Tope de gasto para las funciones que se añadan en el futuro
setGlobalOptions({ maxInstances: 10 });
