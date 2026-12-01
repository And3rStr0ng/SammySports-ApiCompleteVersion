/* Botón "Ir a la tienda" del panel admin.
 *
 * La sesión de administrador vive en una cookie del servidor (JSESSIONID, httpOnly) que
 * viaja sola a TODAS las páginas del mismo sitio. Por eso, al entrar a la tienda sigues
 * siendo admin: allí aparece el botón "Volver al panel" en lugar de "Iniciar sesión".
 *
 * Este script solo agrega una comprobación: antes de salir confirma con el servidor que
 * la sesión sigue activa. Si venció, admin-session.js te lleva al inicio de sesión (en vez
 * de dejarte en la tienda como visitante sin avisar).
 * Requiere config.js y api.js. Ctrl/Cmd+clic abre la tienda en otra pestaña sin pasar por aquí.
 */
(function () {
  document.addEventListener('click', async function (e) {
    var a = e.target.closest('[data-ir-tienda]');
    if (!a || e.button !== 0 || e.ctrlKey || e.metaKey || e.shiftKey || e.altKey) return;
    e.preventDefault();

    a.setAttribute('aria-busy', 'true');
    try {
      await window.SammyAPI.me();          // 401 => dispara 'sammy:session-expired' (login)
      location.href = a.href;
    } catch (err) {
      // Sin conexión con el servidor: se navega igual; si fue 401 ya redirigió admin-session.js
      if (!err || err.status !== 401) location.href = a.href;
    } finally {
      a.removeAttribute('aria-busy');
    }
  });
})();
