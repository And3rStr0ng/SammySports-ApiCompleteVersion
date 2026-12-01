/* Sammy Sports | Carrito de cotización (localStorage)
 *
 * Misma clave y formato que ya usaba el proyecto ('sammy_cotizacion'), con un
 * campo nuevo: productId (el identificador que la API espera).
 * Item: { id, productId, nombre, detalle, imagen, talla, cantidad }
 */
(function () {
  var KEY = 'sammy_cotizacion';
  var TALLAS = ['S', 'M', 'L', 'XL'];
  var MIN = 1, MAX = 99;

  var limitar = function (n) { return Math.min(MAX, Math.max(MIN, n)); };

  function leer() {
    try {
      var d = JSON.parse(localStorage.getItem(KEY));
      if (!Array.isArray(d)) return [];
      return d
        .filter(function (a) { return a && typeof a.id === 'string' && typeof a.nombre === 'string'; })
        .map(function (a) {
          return {
            id: a.id,
            productId: String(a.productId || a.id),
            nombre: a.nombre,
            detalle: String(a.detalle || ''),
            imagen: String(a.imagen || ''),
            talla: TALLAS.indexOf(a.talla) >= 0 ? a.talla : 'M',
            cantidad: limitar(parseInt(a.cantidad, 10) || MIN)
          };
        });
    } catch (_) { return []; }
  }

  function escribir(items) {
    try { localStorage.setItem(KEY, JSON.stringify(items)); } catch (_) {}
    window.dispatchEvent(new CustomEvent('sammy:cart-changed'));
  }

  var Cart = {
    TALLAS: TALLAS, MIN: MIN, MAX: MAX, limitar: limitar,
    get: leer,
    count: function () { return leer().reduce(function (s, a) { return s + a.cantidad; }, 0); },

    /* Suma cantidad si el mismo producto con la misma talla ya está */
    add: function (p) {
      var items = leer();
      var talla = TALLAS.indexOf(p.talla) >= 0 ? p.talla : 'M';
      var cant = limitar(parseInt(p.cantidad, 10) || MIN);
      var ex = items.find(function (a) { return a.productId === p.productId && a.talla === talla; });
      if (ex) ex.cantidad = limitar(ex.cantidad + cant);
      else items.push({ id: p.productId + '__' + talla, productId: p.productId, nombre: p.nombre,
                        detalle: p.detalle || '', imagen: p.imagen || '', talla: talla, cantidad: cant });
      escribir(items);
    },
    setCantidad: function (id, cant) {
      var items = leer(); var a = items.find(function (x) { return x.id === id; });
      if (a) { a.cantidad = limitar(cant); escribir(items); }
    },
    setTalla: function (id, talla) {
      var items = leer(); var a = items.find(function (x) { return x.id === id; });
      if (!a || TALLAS.indexOf(talla) < 0) return;
      // Si ya existe otra línea igual con esa talla, se fusionan
      var otra = items.find(function (x) { return x !== a && x.productId === a.productId && x.talla === talla; });
      if (otra) { otra.cantidad = limitar(otra.cantidad + a.cantidad); items.splice(items.indexOf(a), 1); }
      else { a.talla = talla; a.id = a.productId + '__' + talla; }
      escribir(items);
    },
    remove: function (id) { escribir(leer().filter(function (x) { return x.id !== id; })); },
    clear: function () { escribir([]); }
  };

  window.SammyCart = Cart;
})();
