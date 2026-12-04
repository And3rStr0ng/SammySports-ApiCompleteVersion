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

  // Perfil del menú lateral (nombre + foto). Se pinta al instante con lo último conocido
  // y se refresca con lo guardado en MySQL, así un cambio en Configuración se ve en todo el panel.
  var CLAVE_PERFIL = 'sammy_perfil_admin';
  var nombre = document.querySelector('.sidebar-profile h3');
  var foto = document.querySelector('.sidebar-profile img');
  var porDefecto = foto ? foto.getAttribute('src') : '';

  function pintarPerfil(p) {
    if (!p) return;
    if (nombre && p.nombre) nombre.textContent = p.nombre;
    if (foto) foto.src = p.foto ? new URL(p.foto, C.ROOT).href : porDefecto;
  }
  window.SammyPerfil = {
    pintar: function (p) {
      pintarPerfil(p);
      try { sessionStorage.setItem(CLAVE_PERFIL, JSON.stringify(p)); } catch (_) {}
    }
  };

  var u = S.get();
  if (u && nombre && u.name) nombre.textContent = u.name;
  try { pintarPerfil(JSON.parse(sessionStorage.getItem(CLAVE_PERFIL))); } catch (_) {}

  if (window.SammyAPI && (nombre || foto)) {
    window.SammyAPI.http('GET', '/admin/configuracion').then(function (cfg) {
      window.SammyPerfil.pintar({ nombre: cfg.nombre, foto: cfg.foto || '' });
    }).catch(function () { /* sin sesión de admin: no se toca el menú */ });
  }
});
