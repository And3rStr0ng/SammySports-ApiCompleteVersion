/* Tu cotización | Sammy Sports
 *
 *  - Lee el carrito (SammyCart) y dibuja los productos.
 *  - Talla (S, M, L, XL), botones − / + (mín. 1, máx. 99) y × para quitar.
 *  - Sin artículos: estado vacío y envío desactivado.
 *  - Validación del formulario (ids: n, w, c, nt, terms).
 *  - Al enviar: POST /quotes a la API. Si sale bien muestra la referencia y
 *    ofrece continuar por WhatsApp; si falla, deja los datos intactos y
 *    ofrece WhatsApp como respaldo (ver config.js).
 */
document.addEventListener('DOMContentLoaded', () => {
  const C = window.SAMMY_CONFIG;
  const Cart = window.SammyCart;
  const { TALLAS } = Cart;

  const lista = document.getElementById('lista-cotizacion');
  const vacia = document.getElementById('cotizacion-vacia');
  const form = document.getElementById('form-cotizacion');
  const btnEnviar = document.getElementById('btn-enviar');
  const inNombre = document.getElementById('n');
  const inWhatsapp = document.getElementById('w');
  const inCorreo = document.getElementById('c');
  const inNotas = document.getElementById('nt');
  const alerta = document.getElementById('cotizacion-alert');
  const exito = document.getElementById('cotizacion-exito');
  if (!lista || !form) return;

  /* Prellenar con la cuenta, si hay sesión */
  const user = window.SammySession.get();
  if (user) {
    if (user.name && !inNombre.value) inNombre.value = user.name;
    if (user.phone && !inWhatsapp.value) inWhatsapp.value = user.phone;
    if (user.email && inCorreo && !inCorreo.value) inCorreo.value = user.email;
  }

  /* ---------- Dibujo (DOM, sin innerHTML con datos guardados) ---------- */
  function el(tag, props = {}, hijos = []) {
    const nodo = document.createElement(tag);
    Object.entries(props).forEach(([k, v]) => {
      if (k === 'text') nodo.textContent = v;
      else nodo.setAttribute(k, v);
    });
    hijos.forEach((h) => nodo.append(h));
    return nodo;
  }

  function crearTarjeta(a) {
    const select = el('select', { class: 'form-select w-auto', 'aria-label': 'Talla' },
      TALLAS.map((t) => {
        const op = el('option', { value: t, text: `Talla ${t}` });
        if (t === a.talla) op.selected = true;
        return op;
      }));

    const qty = el('div', { class: 'qty' }, [
      el('button', { type: 'button', 'data-qty': '-1', 'aria-label': 'Disminuir', text: '−' }),
      el('span', { class: 'qty-val', text: String(a.cantidad) }),
      el('button', { type: 'button', 'data-qty': '1', 'aria-label': 'Aumentar', text: '+' }),
    ]);

    const img = el('img', { alt: a.nombre });
    if (a.imagen) img.src = a.imagen;

    return el('div', { class: 'cart-item d-flex gap-3', 'data-id': a.id }, [
      el('div', { class: 'cart-img' }, [img]),
      el('div', { class: 'flex-grow-1' }, [
        el('div', { class: 'd-flex justify-content-between' }, [
          el('h3', { class: 'h6 fw-bold mb-1', text: a.nombre }),
          el('button', { type: 'button', class: 'btn-remove', 'data-remove': '',
                         'aria-label': `Eliminar ${a.nombre}`, text: '×' }),
        ]),
        el('p', { class: 'small text-secondary mb-3', text: a.detalle }),
        el('div', { class: 'd-flex flex-wrap align-items-center gap-3' }, [select, qty]),
      ]),
    ]);
  }

  function dibujar() {
    const items = Cart.get();
    lista.replaceChildren(...items.map(crearTarjeta));
    const hay = items.length > 0;
    lista.classList.toggle('d-none', !hay);
    if (vacia) vacia.classList.toggle('d-none', hay || !exito.classList.contains('d-none'));
    if (btnEnviar) btnEnviar.disabled = !hay;
  }

  /* ---------- Interacciones ---------- */
  const idDe = (nodo) => nodo.closest('.cart-item')?.dataset.id;

  lista.addEventListener('click', (e) => {
    const id = idDe(e.target);
    if (!id) return;
    const btnQty = e.target.closest('[data-qty]');
    const btnQuitar = e.target.closest('[data-remove]');
    if (btnQuitar) { Cart.remove(id); dibujar(); return; }
    if (btnQty) {
      const a = Cart.get().find((x) => x.id === id);
      if (a) { Cart.setCantidad(id, a.cantidad + parseInt(btnQty.dataset.qty, 10)); dibujar(); }
    }
  });

  lista.addEventListener('change', (e) => {
    if (!e.target.matches('select')) return;
    const id = idDe(e.target);
    if (id) { Cart.setTalla(id, e.target.value); dibujar(); }
  });

  /* ---------- Formulario ---------- */
  // Celular colombiano: 10 dígitos que empiezan por 3, con o sin prefijo 57
  const digitos = () => inWhatsapp.value.replace(/\D/g, '');
  const celularValido = () => /^(57)?3\d{9}$/.test(digitos());
  const validarWhatsapp = () => inWhatsapp.setCustomValidity(celularValido() ? '' : 'Número inválido');
  inWhatsapp.addEventListener('input', validarWhatsapp);

  const telefonoE164 = () => '+57' + digitos().slice(-10);

  function payload() {
    return {
      customer: {
        name: inNombre.value.trim(),
        phone: telefonoE164(),
        email: inCorreo && inCorreo.value.trim() ? inCorreo.value.trim() : null,
      },
      items: Cart.get().map((a) => ({
        productId: a.productId, name: a.nombre, size: a.talla, quantity: a.cantidad,
      })),
      notes: inNotas.value.trim(),
      source: 'web-cotizacion',
    };
  }

  function mensajeWhatsApp(ref) {
    const lineas = Cart.get().map((a, i) => `${i + 1}. ${a.nombre} - Talla ${a.talla} (x${a.cantidad})`);
    const notas = inNotas.value.trim();
    return [
      'Hola Sammy Sports, quiero una cotización:',
      ref ? `Referencia: ${ref}` : null,
      '',
      '*Productos*',
      ...lineas,
      '',
      `*Nombre:* ${inNombre.value.trim()}`,
      `*WhatsApp:* ${telefonoE164().replace('+57', '+57 ')}`,
      notas ? `*Notas:* ${notas}` : null,
    ].filter((l) => l !== null).join('\n');
  }

  const urlWhatsApp = (ref) =>
    `https://wa.me/${C.WHATSAPP_NUMERO}?text=${encodeURIComponent(mensajeWhatsApp(ref))}`;

  function abrirWhatsApp(ref) {
    const a = document.createElement('a');
    a.href = urlWhatsApp(ref); a.target = '_blank'; a.rel = 'noopener';
    document.body.appendChild(a); a.click(); a.remove();
  }

  function mostrarError(texto, conRespaldo) {
    alerta.className = 'alert alert-danger small';
    alerta.replaceChildren(document.createTextNode(texto));
    if (conRespaldo && C.WHATSAPP_COMO_RESPALDO) {
      const b = el('button', { type: 'button', class: 'btn btn-sm btn-outline-danger ms-2', text: 'Enviar por WhatsApp' });
      b.addEventListener('click', () => abrirWhatsApp(null));
      alerta.append(' ', b);
    }
    alerta.classList.remove('d-none');
  }

  function mostrarExito(ref) {
    const texto = el('span', { text: `¡Listo! Recibimos tu solicitud. Referencia: ${ref}. Te contactaremos por WhatsApp.` });
    exito.replaceChildren(texto);
    if (C.WHATSAPP_TRAS_ENVIAR) {
      const b = el('button', { type: 'button', class: 'btn btn-sm btn-sammy ms-2', text: 'Continuar por WhatsApp' });
      b.addEventListener('click', () => abrirWhatsApp(ref));
      exito.append(' ', b);
    }
    exito.classList.remove('d-none');
    exito.scrollIntoView({ behavior: 'smooth', block: 'center' });
  }

  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    window.SammyUI.ocultarAlerta(alerta);
    validarWhatsapp();
    form.classList.add('was-validated');

    if (Cart.get().length === 0) return;
    if (!form.checkValidity()) { form.querySelector(':invalid')?.focus(); return; }

    window.SammyUI.cargando(btnEnviar, true, 'Enviando...');
    try {
      const r = await window.SammyAPI.createQuote(payload());
      mostrarExito(r.id);
      Cart.clear();
      form.reset();
      form.classList.remove('was-validated');
      dibujar();
    } catch (err) {
      const camposMarcados = window.SammyUI.marcarCampos(form, err.fields,
        { 'customer.name': 'n', 'customer.phone': 'w', 'customer.email': 'c', notes: 'nt' });
      mostrarError(err.message || 'No pudimos enviar la cotización.', !camposMarcados);
    } finally {
      window.SammyUI.cargando(btnEnviar, false);
      btnEnviar.disabled = Cart.get().length === 0;
    }
  });

  dibujar();
});
