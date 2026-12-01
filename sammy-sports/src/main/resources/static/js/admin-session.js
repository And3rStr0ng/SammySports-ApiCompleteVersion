/* Sammy Sports | Sesión del panel admin
 *  - Cierre de sesión real en los enlaces con data-logout
 *  - Si la sesión vence (401 de la API), vuelve al login
 *  - Muestra el nombre del usuario en el perfil del menú lateral
 * Requiere config.js y api.js (y guard.js en <head> para proteger la página).
 */
document.addEventListener('DOMContentLoaded', function () {
  var C = window.SAMMY_CONFIG, S = window.SammySession;
  var login = function () { location.href = new URL(C.RUTAS.LOGIN, C.ROOT).href; };

  document.addEventListener('click', function (e) {
    if (!e.target.closest('[data-logout]')) return;
    e.preventDefault();
    window.SammyAPI.logout().finally(function () { S.clear(); login(); });
  });
  window.addEventListener('sammy:session-expired', login);

  var u = S.get();
  var nombre = document.querySelector('.sidebar-profile h3');
  if (u && nombre && u.name) nombre.textContent = u.name;
});
