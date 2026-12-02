/* Inicio | Sammy Sports — formulario "Solicita tu cotización"
 * Envía a POST /quotes (solicitud general, sin productos concretos).
 */
document.addEventListener('DOMContentLoaded', () => {
  const form = document.getElementById('form-home');
  if (!form) return;
  const alerta = document.getElementById('home-alert');
  const UI = window.SammyUI;
  const $ = (id) => document.getElementById(id);

  const user = window.SammySession.get();
  if (user) {
    if (user.name && !$('nombre').value) $('nombre').value = user.name;
    if (user.email && !$('correo').value) $('correo').value = user.email;
    if (user.phone && !$('tel').value) $('tel').value = user.phone;
  }

  // Celular colombiano: 10 dígitos que empiezan por 3, con o sin prefijo 57. El servidor lo exige como +57XXXXXXXXXX.
  const digitos = () => $('tel').value.replace(/\D/g, '');
  const celularValido = () => /^(57)?3\d{9}$/.test(digitos());
  const validarTel = () => $('tel').setCustomValidity(celularValido() ? '' : 'Escribe un celular colombiano de 10 dígitos (ej: 300 123 4567).');
  $('tel').addEventListener('input', validarTel);

  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    UI.ocultarAlerta(alerta);
    UI.limpiarCampos(form);
    validarTel();
    if (!form.checkValidity()) { form.reportValidity(); return; }

    const btn = form.querySelector('[type="submit"]');
    UI.cargando(btn, true, 'Enviando...');
    try {
      const cant = parseInt($('cant').value, 10);
      const r = await window.SammyAPI.createQuote({
        customer: { name: $('nombre').value.trim(), email: $('correo').value.trim(), phone: '+57' + digitos().slice(-10) },
        items: [],
        request: {
          category: $('tipo').value,
          estimatedQuantity: Number.isFinite(cant) ? cant : null,
        },
        notes: $('msg').value.trim(),
        source: 'web-home',
      });
      form.reset();
      UI.alerta(alerta, 'success', `¡Gracias! Recibimos tu solicitud (ref. ${r.id}). Te escribiremos pronto.`);
    } catch (err) {
      UI.marcarCampos(form, err.fields,
        { 'customer.name': 'nombre', 'customer.email': 'correo', 'customer.phone': 'tel', 'request.estimatedQuantity': 'cant', notes: 'msg' });
      UI.alerta(alerta, 'danger', err.message || 'No pudimos enviar tu solicitud.');
    } finally {
      UI.cargando(btn, false);
    }
  });
});
