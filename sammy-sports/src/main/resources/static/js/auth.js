/* Sammy Sports | Flujo de autenticación
 *  inicioSesion.html          -> #form-login
 *  crearCuenta.html           -> #form-registro
 *  Recuperarcontrasena.html   -> #form-recuperar (paso 1) y #form-verificar (paso 2)
 *  cambiocontrasena.html      -> #form-reset
 */
document.addEventListener('DOMContentLoaded', function () {
  var API = window.SammyAPI, S = window.SammySession, UI = window.SammyUI;
  var $ = function (id) { return document.getElementById(id); };
  var alerta = $('form-alert');

  var RESET = 'sammy_reset'; // estado temporal del flujo de recuperación
  var estado = {
    get: function () { try { return JSON.parse(sessionStorage.getItem(RESET)) || {}; } catch (_) { return {}; } },
    set: function (o) { try { sessionStorage.setItem(RESET, JSON.stringify(Object.assign(estado.get(), o))); } catch (_) {} },
    clear: function () { try { sessionStorage.removeItem(RESET); } catch (_) {} }
  };

  var msgFlash = UI.flash.take();
  if (msgFlash) UI.alerta(alerta, msgFlash.tipo, msgFlash.texto);

  /* Envoltorio común: valida, bloquea el botón, captura errores de la API */
  function manejar(form, mapaCampos, accion, textoCarga) {
    form.addEventListener('submit', async function (e) {
      e.preventDefault();
      UI.ocultarAlerta(alerta);
      UI.limpiarCampos(form);
      if (!form.checkValidity()) { form.reportValidity(); return; }
      var btn = form.querySelector('[type="submit"]');
      UI.cargando(btn, true, textoCarga);
      try {
        await accion();
      } catch (err) {
        var conCampos = UI.marcarCampos(form, err.fields, mapaCampos);
        if (conCampos) form.reportValidity();
        UI.alerta(alerta, 'danger', err.message || 'Ocurrió un error. Inténtalo de nuevo.');
      } finally {
        UI.cargando(btn, false);
      }
    });
  }

  /* ---------- Inicio de sesión ---------- */
  var fLogin = $('form-login');
  if (fLogin) {
    if (window.SAMMY_CONFIG.USE_MOCK && !msgFlash) {
      UI.alerta(alerta, 'info', 'Modo demo (sin servidor): admin@sammysports.com / Admin12345');
    }
    if (S.isLogged()) destinoTrasLogin(S.get());
    manejar(fLogin, { email: 'correo', password: 'clave' }, async function () {
      var r = await API.login($('correo').value.trim(), $('clave').value);
      S.set(r.token, r.user, $('recordarme') ? $('recordarme').checked : false);
      destinoTrasLogin(r.user);
    }, 'Ingresando...');
  }
  function destinoTrasLogin(user) {
    var next = UI.siguienteSeguro();
    if (next) return UI.ir(next);
    UI.ir(user && user.role === 'admin' ? 'ADMIN' : 'HOME');
  }

  /* ---------- Crear cuenta ---------- */
  var fReg = $('form-registro');
  if (fReg) {
    manejar(fReg, { name: 'nombre', email: 'correo', phone: 'telefono', password: 'nueva' }, async function () {
      var digitos = $('telefono').value.replace(/\D/g, '');
      if (!/^(57)?3\d{9}$/.test(digitos)) {
        throw Object.assign(new Error('Revisa el número de WhatsApp (10 dígitos, con o sin +57).'),
          { fields: { phone: 'Número inválido' } });
      }
      var tel = '+57' + digitos.slice(-10);
      await API.register({
        name: $('nombre').value.trim(),
        email: $('correo').value.trim(),
        phone: tel,
        password: $('nueva').value
      });
      UI.flash.set('success', 'Cuenta creada. Ya puedes iniciar sesión.');
      UI.ir('LOGIN');
    }, 'Creando cuenta...');
  }

  /* ---------- Recuperar contraseña: paso 1 (pedir código) ---------- */
  var fRec = $('form-recuperar');
  var fVer = $('form-verificar');
  var reenviar = $('reenviar');
  var inputsCodigo = Array.from(document.querySelectorAll('.codigo-input'));
  var COOLDOWN = 60, restante = 0, reloj = null;

  function arrancarEspera() {
    if (!reenviar) return;
    restante = COOLDOWN;
    reenviar.classList.add('disabled');
    reenviar.setAttribute('aria-disabled', 'true');
    clearInterval(reloj);
    reloj = setInterval(function () {
      restante--;
      if (restante <= 0) {
        clearInterval(reloj);
        reenviar.textContent = 'Reenviar código';
        reenviar.classList.remove('disabled');
        reenviar.removeAttribute('aria-disabled');
      } else { reenviar.textContent = 'Reenviar código (' + restante + ' s)'; }
    }, 1000);
    reenviar.textContent = 'Reenviar código (' + restante + ' s)';
  }

  async function pedirCodigo(email) {
    var r = await API.forgotPassword(email);
    estado.set({ email: email });
    UI.alerta(alerta, 'success', r.message || 'Si el correo está registrado, te enviamos un código de 6 dígitos.');
    if (r.devCode) UI.toast('Modo demo (sin correo real): tu código es ' + r.devCode, 'primary');
    arrancarEspera();
    if (inputsCodigo[0]) inputsCodigo[0].focus();
  }

  if (fRec) {
    var guardado = estado.get().email;
    if (guardado && $('correo')) $('correo').value = guardado;
    manejar(fRec, { email: 'correo' }, function () { return pedirCodigo($('correo').value.trim()); }, 'Enviando...');
  }
  if (reenviar) {
    reenviar.addEventListener('click', async function (e) {
      e.preventDefault();
      if (restante > 0) return;
      var correo = $('correo');
      if (!correo || !correo.checkValidity() || !correo.value.trim()) { correo && correo.reportValidity(); return; }
      try { await pedirCodigo(correo.value.trim()); }
      catch (err) { UI.alerta(alerta, 'danger', err.message); }
    });
  }

  /* Casillas del código: solo dígitos, avance automático, pegar 6 dígitos */
  inputsCodigo.forEach(function (el, i, all) {
    el.addEventListener('input', function () {
      el.value = el.value.replace(/\D/g, '');
      if (el.value && all[i + 1]) all[i + 1].focus();
    });
    el.addEventListener('keydown', function (e) {
      if (e.key === 'Backspace' && !el.value && all[i - 1]) all[i - 1].focus();
    });
    el.addEventListener('paste', function (e) {
      var t = (e.clipboardData || window.clipboardData).getData('text').replace(/\D/g, '');
      if (!t) return;
      e.preventDefault();
      all.forEach(function (c, k) { c.value = t[k] || ''; });
      (all[Math.min(t.length, all.length) - 1] || el).focus();
    });
  });

  /* ---------- Recuperar contraseña: paso 2 (verificar código) ---------- */
  if (fVer) {
    manejar(fVer, null, async function () {
      var codigo = inputsCodigo.map(function (c) { return c.value; }).join('');
      if (!/^\d{6}$/.test(codigo)) throw new Error('Escribe los 6 dígitos del código.');
      var email = estado.get().email || ($('correo') && $('correo').value.trim());
      if (!email) throw new Error('Primero escribe tu correo y pide el código.');
      var r = await API.verifyCode(email, codigo);
      estado.set({ email: email, resetToken: r.resetToken });
      UI.ir('CAMBIO');
    }, 'Verificando...');
  }

  /* ---------- Nueva contraseña ---------- */
  var fReset = $('form-reset');
  if (fReset) {
    var st = estado.get();
    if (!st.email || !st.resetToken) { UI.flash.set('warning', 'Primero verifica el código que te enviamos.'); UI.ir('RECUPERAR'); return; }
    if ($('reset-email')) $('reset-email').textContent = st.email;
    manejar(fReset, { password: 'nueva' }, async function () {
      var s = estado.get();
      await API.resetPassword(s.email, s.resetToken, $('nueva').value);
      estado.clear();
      UI.flash.set('success', 'Contraseña actualizada. Inicia sesión con la nueva.');
      UI.ir('LOGIN');
    }, 'Actualizando...');
  }
});
