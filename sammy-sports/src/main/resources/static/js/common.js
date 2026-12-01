/* Sammy Sports | Comportamiento común a todas las páginas
 *  - Estado de sesión en la barra (login / usuario / admin / salir)
 *  - Contador del carrito
 *  - Mostrar/ocultar contraseña y coincidencia de contraseñas
 */
document.addEventListener('DOMContentLoaded', function () {
  var S = window.SammySession, UI = window.SammyUI;

  /* ---------- Barra: sesión ---------- */
  function pintarSesion() {
    var user = S.get();
    var logged = S.isLogged() && !!user;
    document.querySelectorAll('[data-auth="guest"]').forEach(function (e) { e.classList.toggle('d-none', logged); });
    document.querySelectorAll('[data-auth="user"]').forEach(function (e) { e.classList.toggle('d-none', !logged); });
    document.querySelectorAll('[data-auth="admin"]').forEach(function (e) {
      e.classList.toggle('d-none', !(logged && user.role === 'admin'));
    });
    document.querySelectorAll('[data-user-name]').forEach(function (e) {
      e.textContent = logged ? String(user.name || user.email || '').split(' ')[0] : '';
    });
  }
  pintarSesion();

  document.addEventListener('click', function (e) {
    var out = e.target.closest('[data-logout]');
    if (!out) return;
    e.preventDefault();
    window.SammyAPI.logout().finally(function () {
      S.clear();
      UI.ir('HOME');
    });
  });

  window.addEventListener('sammy:session-expired', function () {
    pintarSesion();
    UI.flash.set('warning', 'Tu sesión venció. Inicia sesión de nuevo.');
    if (!/inicioSesion\.html$/.test(location.pathname)) {
      UI.ir('LOGIN');
    }
  });

  /* ---------- Barra: contador del carrito ---------- */
  function pintarCarrito() {
    if (!window.SammyCart) return;
    var n = window.SammyCart.count();
    document.querySelectorAll('[data-cart-count]').forEach(function (b) {
      b.textContent = n > 99 ? '99+' : String(n);
      b.classList.toggle('d-none', n === 0);
    });
  }
  pintarCarrito();
  window.addEventListener('sammy:cart-changed', pintarCarrito);
  window.addEventListener('storage', pintarCarrito); // otra pestaña

  /* ---------- Mostrar/ocultar contraseña ---------- */
  document.addEventListener('click', function (e) {
    var p = e.target.closest('[data-toggle-pw]');
    if (!p) return;
    var i = p.parentElement.querySelector('input');
    var mostrar = i.type === 'password';
    i.type = mostrar ? 'text' : 'password';
    p.querySelector('i').className = mostrar ? 'bi bi-eye-slash' : 'bi bi-eye';
    p.setAttribute('aria-pressed', String(mostrar));
  });

  /* ---------- Coincidencia de contraseñas ---------- */
  var np = document.getElementById('nueva');
  var cp = document.getElementById('confirmar');
  var msg = document.getElementById('matchMsg');
  if (np && cp && msg) {
    var chk = function () {
      if (!cp.value) { msg.textContent = ''; cp.setCustomValidity(''); return; }
      var ok = np.value === cp.value;
      msg.textContent = ok ? 'Las contraseñas coinciden.' : 'Las contraseñas no coinciden.';
      msg.className = 'match-msg ' + (ok ? 'text-success' : 'text-danger');
      cp.setCustomValidity(ok ? '' : 'No coinciden');
    };
    np.addEventListener('input', chk);
    cp.addEventListener('input', chk);
  }
});
