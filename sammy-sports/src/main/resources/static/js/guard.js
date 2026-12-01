/* Sammy Sports | Protección de páginas (para el panel admin y similares)
 *
 * Uso, en cada página protegida (después de config.js y api.js):
 *   <script src="../js/guard.js" data-require="admin"></script>
 *   data-require="login" -> cualquier usuario con sesión
 *   data-require="admin" -> solo rol admin
 *
 * IMPORTANTE: esto solo oculta pantallas. La seguridad real está en el
 * backend, que debe validar el token y el rol en cada endpoint.
 */
(function () {
  var C = window.SAMMY_CONFIG, S = window.SammySession;
  var req = (document.currentScript && document.currentScript.dataset.require) || 'login';
  var user = S.get();
  var ok = S.isLogged() && user && (req !== 'admin' || user.role === 'admin');
  if (ok) return;
  var login = new URL(C.RUTAS.LOGIN, C.ROOT);
  var actual = location.pathname.replace(new URL(C.ROOT).pathname, '') + location.search;
  login.searchParams.set('next', actual);
  location.replace(login.href);
})();
