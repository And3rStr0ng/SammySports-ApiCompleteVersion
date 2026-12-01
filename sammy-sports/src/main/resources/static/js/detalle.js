/* Detalle de producto | Sammy Sports
 *
 * Una sola página (producto.html?p=<slug>) para todos los productos: los datos
 * salen de GET /api/products/{slug}. Si el admin cambia precio, fotos o descripción,
 * se ve aquí al recargar. Si lo oculta, la página muestra "no disponible".
 *
 *  - Miniaturas: cambian la imagen principal.
 *  - Botones − / + de cantidad (mín. 1, máx. 99) y selector de talla (#talla).
 *  - "Agregar a la cotización": guarda en el carrito (SammyCart) y sigue al
 *    enlace a cotizacion.html.
 */
document.addEventListener('DOMContentLoaded', async () => {
  const $ = (id) => document.getElementById(id);
  const estado = $('p-estado');
  const contenido = $('p-contenido');
  const slug = new URLSearchParams(location.search).get('p');
  const COP = new Intl.NumberFormat('es-CO', { maximumFractionDigits: 0 });
  const { limitar, MIN } = window.SammyCart;

  if (!slug) { estado.textContent = 'Producto no especificado.'; return; }

  let p;
  try {
    p = await window.SammyAPI.http('GET', '/products/' + encodeURIComponent(slug));
  } catch (e) {
    estado.textContent = e.status === 404
      ? 'Este producto ya no está disponible en el catálogo.'
      : 'No pudimos cargar el producto. Inténtalo de nuevo.';
    const volver = document.createElement('a');
    volver.href = 'catalogo.html';
    volver.className = 'btn btn-sammy mt-3 d-block mx-auto w-auto';
    volver.textContent = 'Volver al catálogo';
    estado.insertAdjacentElement('afterend', volver);
    return;
  }

  /* ---------- Pintar datos ---------- */
  document.title = p.name + ' | Sammy Sports';
  $('p-miga').textContent = p.name;
  $('p-nombre').textContent = p.name;
  $('p-precio').textContent = '$' + COP.format(p.price) + ' COP';
  $('p-descripcion').textContent = p.description || '';
  $('p-stock').textContent = p.available ? 'En stock' : 'Sin stock por ahora';

  const principal = $('mainImage');
  const imgs = p.images && p.images.length ? p.images : ['img/futbol/imagen.jpg'];
  principal.setAttribute('src', imgs[0]);
  principal.alt = p.name;

  const cont = $('p-miniaturas');
  if (imgs.length > 1) {
    imgs.forEach((ruta, i) => {
      const col = document.createElement('div');
      col.className = 'col-3';
      const m = document.createElement('img');
      m.setAttribute('src', ruta);
      m.className = 'thumb' + (i === 0 ? ' active' : '');
      m.alt = 'Vista ' + (i + 1);
      m.addEventListener('click', () => {
        principal.setAttribute('src', ruta);
        cont.querySelectorAll('.thumb').forEach((t) => t.classList.toggle('active', t === m));
      });
      col.append(m);
      cont.append(col);
    });
  }

  estado.remove();
  contenido.classList.remove('d-none');

  /* ---------- Cantidad ---------- */
  const qty = document.querySelector('.qty');
  const valor = qty.querySelector('.qty-val');
  qty.addEventListener('click', (e) => {
    const btn = e.target.closest('[data-qty]');
    if (!btn) return;
    const actual = parseInt(valor.textContent, 10) || MIN;
    valor.textContent = String(limitar(actual + parseInt(btn.dataset.qty, 10)));
  });

  /* ---------- Agregar a la cotización ---------- */
  const resumen = () => {
    const t = (p.description || '').replace(/\s+/g, ' ').trim().split(/[:.]/)[0].trim();
    return t.length > 90 ? t.slice(0, 87).trimEnd() + '…' : t;
  };
  const btn = qty.closest('.card').querySelector('a[href$="cotizacion.html"]');
  // El enlace sigue navegando a cotizacion.html; guardamos antes de salir
  btn.addEventListener('click', () => {
    window.SammyCart.add({
      productId: p.id,
      nombre: p.name,
      detalle: resumen(),
      imagen: imgs[0],
      talla: $('talla') ? $('talla').value : 'M',
      cantidad: limitar(parseInt(valor.textContent, 10) || MIN),
    });
  });
});
