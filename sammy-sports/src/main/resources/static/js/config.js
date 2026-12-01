/* Sammy Sports | Configuración central
 *
 * ÚNICO archivo que hay que tocar para conectar el frontend a la API:
 *   1. Cambia API_BASE_URL por la URL real de tu backend.
 *   2. Pon USE_MOCK en false.
 *
 * Con USE_MOCK en true todo funciona sin backend (datos en localStorage),
 * útil para desarrollar y demostrar el flujo.
 */
(function () {
  // Raíz del sitio, calculada desde la ruta de este script: funciona igual
  // desde index.html que desde detallesuniformes/xxx/yyy.html.
  var ROOT = new URL('../', document.currentScript.src).href;

  window.SAMMY_CONFIG = Object.freeze({
    API_BASE_URL: '/api',                      // misma app Spring Boot (sin CORS)
    USE_MOCK: false,                           // true = datos locales sin servidor
    TIMEOUT_MS: 15000,

    // false: token Bearer guardado en el navegador.
    // true : cookie httpOnly emitida por el backend (más segura; requiere
    //        CORS con credenciales y SameSite configurado en el servidor).
    USE_COOKIES: true,

    WHATSAPP_NUMERO: '573247673451',
    // Tras guardar la cotización en la API, ofrece continuar por WhatsApp.
    WHATSAPP_TRAS_ENVIAR: true,
    // Si la API falla, deja enviar la cotización por WhatsApp como respaldo.
    WHATSAPP_COMO_RESPALDO: true,

    ROOT: ROOT,
    RUTAS: {
      HOME: 'index.html',
      LOGIN: 'inicioSesion.html',
      REGISTRO: 'crearCuenta.html',
      RECUPERAR: 'Recuperarcontrasena.html',
      CAMBIO: 'cambiocontrasena.html',
      COTIZACION: 'cotizacion.html',
      ADMIN: 'admin/panelControl.html'
    }
  });
})();
