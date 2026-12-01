/* Sammy Sports | Utilidades de interfaz
 * SammyUI.toast / alerta / ocultarAlerta / cargando / ir / url / flash /
 * marcarCampos / siguienteSeguro
 */
(function () {
  var C = window.SAMMY_CONFIG;

  function url(ruta) { return new URL(C.RUTAS[ruta] || ruta, C.ROOT).href; }
  function ir(ruta) { window.location.href = url(ruta); }

  /* Redirección tras login: solo rutas internas relativas (evita open redirect) */
  function siguienteSeguro() {
    var next = new URLSearchParams(location.search).get('next');
    if (!next) return null;
    if (/^[a-z][a-z0-9+.-]*:/i.test(next) || next.startsWith('//') || next.startsWith('\\')) return null;
    return next;
  }

  /* Mensaje que sobrevive a una redirección (p. ej. "Cuenta creada") */
  var FLASH = 'sammy_flash';
  var flash = {
    set: function (tipo, texto) { try { sessionStorage.setItem(FLASH, JSON.stringify({ tipo: tipo, texto: texto })); } catch (_) {} },
    take: function () {
      try { var v = JSON.parse(sessionStorage.getItem(FLASH)); sessionStorage.removeItem(FLASH); return v; }
      catch (_) { return null; }
    }
  };

  /* Alerta en línea (un div.alert existente) */
  function alerta(el, tipo, texto) {
    if (!el) return;
    el.className = 'alert alert-' + tipo + ' small';
    el.textContent = texto;
    el.classList.remove('d-none');
  }
  function ocultarAlerta(el) { if (el) el.classList.add('d-none'); }

  /* Botón en estado de carga (evita doble envío) */
  function cargando(btn, activo, textoCarga) {
    if (!btn) return;
    if (activo) {
      btn.dataset.textoOriginal = btn.innerHTML;
      btn.disabled = true;
      btn.innerHTML = '<span class="spinner-border spinner-border-sm me-2" aria-hidden="true"></span>' + (textoCarga || 'Enviando...');
    } else {
      btn.disabled = false;
      if (btn.dataset.textoOriginal) btn.innerHTML = btn.dataset.textoOriginal;
    }
  }

  /* Errores por campo que devuelve la API: { campoApi: 'mensaje' }
   * mapa: { campoApi: 'id-del-input' } */
  function marcarCampos(form, errores, mapa) {
    limpiarCampos(form);
    if (!errores) return false;
    var alguno = false;
    Object.keys(errores).forEach(function (k) {
      var input = form.querySelector('#' + ((mapa && mapa[k]) || k));
      if (!input) return;
      input.setCustomValidity(String(errores[k]));
      input.classList.add('is-invalid');
      input.addEventListener('input', function limpiar() {
        input.setCustomValidity('');
        input.classList.remove('is-invalid');
        input.removeEventListener('input', limpiar);
      });
      if (!alguno) { input.focus(); alguno = true; }
    });
    return alguno;
  }
  function limpiarCampos(form) {
    form.querySelectorAll('.is-invalid').forEach(function (i) { i.classList.remove('is-invalid'); i.setCustomValidity(''); });
  }

  /* Toast de Bootstrap (esquina inferior derecha) */
  function toast(texto, tipo) {
    var cont = document.getElementById('toast-container');
    if (!cont) {
      cont = document.createElement('div');
      cont.id = 'toast-container';
      cont.className = 'toast-container position-fixed bottom-0 end-0 p-3';
      cont.style.zIndex = 1100;
      document.body.appendChild(cont);
    }
    var t = document.createElement('div');
    t.className = 'toast align-items-center text-bg-' + (tipo || 'dark') + ' border-0';
    t.setAttribute('role', 'status');
    var fila = document.createElement('div');
    fila.className = 'd-flex';
    var cuerpo = document.createElement('div');
    cuerpo.className = 'toast-body';
    cuerpo.textContent = texto;
    var x = document.createElement('button');
    x.type = 'button'; x.className = 'btn-close btn-close-white me-2 m-auto';
    x.setAttribute('data-bs-dismiss', 'toast'); x.setAttribute('aria-label', 'Cerrar');
    fila.append(cuerpo, x); t.append(fila); cont.append(t);
    var instancia = window.bootstrap ? new bootstrap.Toast(t, { delay: 6000 }) : null;
    if (instancia) { t.addEventListener('hidden.bs.toast', function () { t.remove(); }); instancia.show(); }
    else { t.classList.add('show'); setTimeout(function () { t.remove(); }, 6000); }
  }

  window.SammyUI = {
    url: url, ir: ir, siguienteSeguro: siguienteSeguro, flash: flash,
    alerta: alerta, ocultarAlerta: ocultarAlerta, cargando: cargando,
    marcarCampos: marcarCampos, limpiarCampos: limpiarCampos, toast: toast
  };
})();
