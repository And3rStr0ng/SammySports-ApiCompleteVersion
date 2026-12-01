/* Catálogo | Sammy Sports — se dibuja desde GET /api/products + filtros + búsqueda
 *
 *  - Las tarjetas salen de MySQL (tabla productos). Si el admin oculta o edita un
 *    producto en el panel, aquí cambia al recargar.
 *  - Los botones "Cotizar" guardan el producto en el carrito (SammyCart).
 *  - Categorías: sin ninguna marcada se muestra todo; con una o más, solo esas.
 *  - Búsqueda: por nombre, sin distinguir mayúsculas ni tildes (se combina con AND).
 *  - Las tarjetas sin data-categoria o con "todas" (p. ej. "¿Tienes una idea
 *    distinta?") siempre se muestran.
 */
document.addEventListener('DOMContentLoaded', async () => {

  /* ---------- Cotizar: guarda el producto en el carrito ---------- */
  // Solo las tarjetas con data-product-id son productos reales.
  document.addEventListener('click', (e) => {
    const enlace = e.target.closest('a[href="cotizacion.html"]');
    const col = enlace?.closest('[data-product-id]');
    if (!col) return;
    window.SammyCart.add({
      productId: col.dataset.productId,
      nombre: col.querySelector('h3')?.textContent.trim() || '',
      detalle: col.querySelector('p.small')?.textContent.trim() || '',
      imagen: col.querySelector('img')?.getAttribute('src') || '',
      talla: 'M',
      cantidad: 1,
    });
  });

  const checkboxes = document.querySelectorAll('#filtros input[type="checkbox"][data-categoria]');
  const buscador = document.getElementById('buscador');
  const grid = document.getElementById('grid-productos');
  const titulo = document.querySelector('#productos .page-title');
  if (!grid || checkboxes.length === 0) return;

  /* ---------- Dibujo de las tarjetas desde la API ---------- */
  const COP = new Intl.NumberFormat('es-CO', { maximumFractionDigits: 0 });
  const el = (tag, cls, texto) => {
    const n = document.createElement(tag);
    if (cls) n.className = cls;
    if (texto != null) n.textContent = texto;
    return n;
  };
  // Primera frase de la descripción, recortada, para la tarjeta
  const resumen = (t) => {
    const f = String(t || '').replace(/\s+/g, ' ').trim().split(/[:.]/)[0].trim();
    return f.length > 90 ? f.slice(0, 87).trimEnd() + '…' : f;
  };

  function tarjeta(p) {
    const col = el('div', 'col');
    col.dataset.categoria = p.category.slug;
    col.dataset.productId = p.id;

    const card = el('div', 'card card-hover h-100 shadow-sm');
    const img = el('img', 'card-img-top p-3');
    img.alt = p.name;
    img.loading = 'lazy';
    img.setAttribute('src', p.image || 'img/futbol/imagen.jpg');

    const cuerpo = el('div', 'card-body d-flex flex-column');
    cuerpo.append(el('h3', 'h6 fw-bold mb-1', p.name), el('p', 'small text-secondary', resumen(p.description)));

    const precio = el('p', 'price mt-auto mb-3', 'Ref: $' + COP.format(p.price) + ' COP');
    cuerpo.append(precio);
    if (!p.available) {
      const b = el('span', 'badge text-bg-secondary align-self-start mb-2', 'Sin stock por ahora');
      cuerpo.insertBefore(b, precio);
    }

    const fila = el('div', 'd-flex gap-2');
    const cot = el('a', 'btn btn-sammy btn-sm flex-fill');
    cot.href = 'cotizacion.html';
    cot.innerHTML = '<i class="bi bi-cart-plus me-1"></i>Cotizar';
    const det = el('a', 'btn btn-sammy-outline btn-sm flex-fill', 'Ver detalle');
    det.href = 'producto.html?p=' + encodeURIComponent(p.id);
    fila.append(cot, det);
    cuerpo.append(fila);

    card.append(img, cuerpo);
    col.append(card);
    return col;
  }

  const estado = el('p', 'text-center text-secondary py-5', 'Cargando catálogo…');
  grid.insertAdjacentElement('afterend', estado);
  try {
    const r = await window.SammyAPI.http('GET', '/products');
    const idea = grid.querySelector(':scope > .col[data-categoria="todas"]');
    (r.items || []).forEach((p) => grid.insertBefore(tarjeta(p), idea));
    estado.remove();
  } catch (e) {
    estado.textContent = 'No pudimos cargar el catálogo. Recarga la página o escríbenos por WhatsApp.';
    return;
  }

  const tarjetas = Array.from(grid.querySelectorAll(':scope > .col'));

  const TITULOS = {
    futbol: 'Uniformes de fútbol',
    baloncesto: 'Uniformes de baloncesto',
    voleibol: 'Uniformes de voleibol',
    escolares: 'Uniformes escolares',
  };
  const TITULO_TODOS = 'Todos los uniformes';
  const TITULO_VARIOS = 'Uniformes seleccionados';
  const TITULO_BUSQUEDA = 'Resultados de la búsqueda';

  // "Atlético" -> "atletico"
  const normalizar = (texto) =>
    texto.toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '').trim();

  const nombres = new Map(
    tarjetas.map((col) => {
      const h3 = col.querySelector('h3');
      return [col, h3 ? normalizar(h3.textContent) : ''];
    })
  );

  const vacio = document.createElement('p');
  vacio.className = 'text-center text-secondary py-5 d-none';
  vacio.textContent = 'No encontramos productos con esos filtros. Prueba otra palabra o desmarca alguna categoría.';
  grid.insertAdjacentElement('afterend', vacio);

  function aplicarFiltros() {
    const activas = Array.from(checkboxes).filter((cb) => cb.checked).map((cb) => cb.dataset.categoria);
    const consulta = buscador ? normalizar(buscador.value) : '';
    let visibles = 0;

    tarjetas.forEach((col) => {
      const cat = col.dataset.categoria;
      const siempreVisible = !cat || cat === 'todas';
      const okCategoria = activas.length === 0 || activas.includes(cat);
      const okBusqueda = consulta === '' || nombres.get(col).includes(consulta);
      const mostrar = siempreVisible || (okCategoria && okBusqueda);
      col.classList.toggle('d-none', !mostrar);
      if (mostrar && !siempreVisible) visibles++;
    });

    vacio.classList.toggle('d-none', visibles > 0);

    if (titulo) {
      if (consulta !== '') titulo.textContent = TITULO_BUSQUEDA;
      else if (activas.length === 0) titulo.textContent = TITULO_TODOS;
      else if (activas.length === 1) titulo.textContent = TITULOS[activas[0]] || TITULO_VARIOS;
      else titulo.textContent = TITULO_VARIOS;
    }
  }

  checkboxes.forEach((cb) => cb.addEventListener('change', aplicarFiltros));
  if (buscador) buscador.addEventListener('input', aplicarFiltros);
  aplicarFiltros(); // Fútbol viene marcado en el HTML
});
