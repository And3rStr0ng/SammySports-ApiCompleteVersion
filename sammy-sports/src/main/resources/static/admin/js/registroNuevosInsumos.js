document.addEventListener("DOMContentLoaded", () => {
  const form = document.getElementById("formInsumo");
  const skuInput = document.getElementById("sku");
  const nombreInput = document.getElementById("nombre");
  const categoriaInput = document.getElementById("categoria");
  const cajaNuevaCategoria = document.getElementById("nuevaCategoria");
  const nuevaCategoriaNombre = document.getElementById("nuevaCategoriaNombre");
  const btnGuardarCategoria = document.getElementById("btnGuardarCategoria");
  const btnCancelarCategoria = document.getElementById("btnCancelarCategoria");
  const OPCION_NUEVA = "__nueva__";
  const proveedorInput = document.getElementById("proveedor");
  const stockInput = document.getElementById("stock");
  const unidadInput = document.getElementById("unidad");
  const costoInput = document.getElementById("costo");
  const alertaInput = document.getElementById("alerta");
  const btnLimpiar = document.getElementById("btnLimpiar");
  const mensajeEstado = document.getElementById("mensajeEstado");
  const tablaInsumos = document.getElementById("tablaInsumos");
  const contadorInsumos = document.getElementById("contadorInsumos");
  const resumenTabla = document.getElementById("resumenTabla");
  const abrirMenuBtn = document.getElementById("abrirMenu");
  const sidebar = document.getElementById("sidebar");

  const URL_INVENTARIO = "Inventario.html";
  const RETRASO_REDIRECCION_MS = 850;
  const COP = new Intl.NumberFormat("es-CO", { maximumFractionDigits: 2 });
  // Insumos guardados en MySQL (GET /api/admin/insumos)
  let insumos = [];

  let timeoutMensaje = null;
  let timeoutRedireccion = null;

  function escaparHTML(texto) {
    const div = document.createElement("div");
    div.textContent = String(texto ?? "");
    return div.innerHTML;
  }

  async function cargarInsumos() {
    try {
      const r = await window.SammyAPI.http("GET", "/admin/insumos");
      insumos = r.items || [];
    } catch (error) {
      insumos = [];
      mostrarMensaje("No se pudo cargar la lista de insumos: " + error.message, "error", false);
    }
    renderizarTabla();
    generarSiguienteSKU();
  }

  // El siguiente INS-### lo calcula el servidor (cuenta también los insumos eliminados,
  // cuyo código sigue guardado y no debe repetirse). Si falla, se estima en el navegador.
  async function generarSiguienteSKU() {
    if (!skuInput) return;
    try {
      const r = await window.SammyAPI.http("GET", "/admin/insumos/siguiente-sku");
      skuInput.value = r.sku;
    } catch (e) {
      let max = 0;
      insumos.forEach((i) => {
        const m = /^INS-(\d+)$/.exec(i.sku || "");
        if (m) max = Math.max(max, Number(m[1]));
      });
      skuInput.value = `INS-${String(max + 1).padStart(3, "0")}`;
    }
  }

  function mostrarMensaje(texto, tipo, autoOcultar = true) {
    if (!mensajeEstado) return;
    clearTimeout(timeoutMensaje);
    mensajeEstado.textContent = texto;
    mensajeEstado.className = `toast ${tipo}`;

    if (autoOcultar) {
      timeoutMensaje = setTimeout(() => {
        mensajeEstado.classList.add("oculto");
      }, 4500);
    }
  }

  /* ---------- Categorías: lista desde MySQL + alta de nuevas ---------- */

  function pintarCategorias(nombres, seleccionar) {
    if (!categoriaInput) return;
    const previa = seleccionar || (categoriaInput.value !== OPCION_NUEVA ? categoriaInput.value : "");
    categoriaInput.innerHTML = "";
    const base = document.createElement("option");
    base.value = "";
    base.textContent = "Seleccione una categoría";
    categoriaInput.appendChild(base);
    nombres.forEach((n) => {
      const o = document.createElement("option");
      o.value = n;
      o.textContent = n;
      categoriaInput.appendChild(o);
    });
    const nueva = document.createElement("option");
    nueva.value = OPCION_NUEVA;
    nueva.textContent = "+ Agregar otra categoría…";
    categoriaInput.appendChild(nueva);
    categoriaInput.value = nombres.includes(previa) ? previa : "";
  }

  async function cargarCategorias() {
    try {
      const r = await window.SammyAPI.http("GET", "/admin/insumos/categorias");
      pintarCategorias(r.items || []);
    } catch (e) {
      /* si falla, quedan las 4 predefinidas del HTML */
    }
  }

  function abrirNuevaCategoria() {
    if (!cajaNuevaCategoria) return;
    cajaNuevaCategoria.classList.remove("oculto");
    nuevaCategoriaNombre.value = "";
    nuevaCategoriaNombre.focus();
  }

  function cerrarNuevaCategoria() {
    if (!cajaNuevaCategoria) return;
    cajaNuevaCategoria.classList.add("oculto");
    nuevaCategoriaNombre.classList.remove("input-error");
    if (categoriaInput.value === OPCION_NUEVA) categoriaInput.value = "";
  }

  async function guardarNuevaCategoria() {
    const nombre = nuevaCategoriaNombre.value.trim().replace(/\s+/g, " ");
    if (!nombre) {
      nuevaCategoriaNombre.classList.add("input-error");
      mostrarMensaje("Escribe el nombre de la nueva categoría.", "error");
      return;
    }
    btnGuardarCategoria.disabled = true;
    try {
      const creada = await window.SammyAPI.http("POST", "/admin/insumos/categorias", { nombre });
      const actuales = Array.from(categoriaInput.options)
        .map((o) => o.value)
        .filter((v) => v && v !== OPCION_NUEVA);
      if (!actuales.includes(creada.nombre)) actuales.push(creada.nombre);
      actuales.sort((a, b) => a.localeCompare(b, "es", { sensitivity: "base" }));
      pintarCategorias(actuales, creada.nombre);
      cajaNuevaCategoria.classList.add("oculto");
      categoriaInput.classList.remove("input-error");
      mostrarMensaje(`Categoría "${creada.nombre}" lista para usar.`, "exito");
    } catch (error) {
      const detalle = error.fields ? Object.values(error.fields).join(" ") : "";
      nuevaCategoriaNombre.classList.add("input-error");
      mostrarMensaje(detalle || error.message, "error");
    } finally {
      btnGuardarCategoria.disabled = false;
    }
  }

  if (categoriaInput) {
    categoriaInput.addEventListener("change", () => {
      if (categoriaInput.value === OPCION_NUEVA) abrirNuevaCategoria();
      else if (cajaNuevaCategoria) cajaNuevaCategoria.classList.add("oculto");
    });
    if (btnGuardarCategoria) btnGuardarCategoria.addEventListener("click", guardarNuevaCategoria);
    if (btnCancelarCategoria) btnCancelarCategoria.addEventListener("click", cerrarNuevaCategoria);
    if (nuevaCategoriaNombre) {
      nuevaCategoriaNombre.addEventListener("keydown", (e) => {
        if (e.key === "Enter") { e.preventDefault(); guardarNuevaCategoria(); }
        if (e.key === "Escape") cerrarNuevaCategoria();
      });
    }
    cargarCategorias();
  }

  function limpiarErroresVisuales() {
    document.querySelectorAll(".input-error").forEach((el) => {
      el.classList.remove("input-error");
    });
  }

  function validarFormulario() {
    limpiarErroresVisuales();
    let esValido = true;

    if (categoriaInput && categoriaInput.value === OPCION_NUEVA) {
      categoriaInput.classList.add("input-error");
      mostrarMensaje("Escribe y agrega la nueva categoría, o elige una de la lista.", "error");
      return false;
    }

    const camposObligatorios = [nombreInput, categoriaInput, stockInput, costoInput];
    camposObligatorios.forEach((campo) => {
      if (!campo || !campo.value.trim()) {
        if (campo) campo.classList.add("input-error");
        esValido = false;
      }
    });

    if (!esValido) {
      mostrarMensaje("Por favor completa todos los campos obligatorios.", "error");
      return false;
    }

    const stock = Number(stockInput.value);
    const costo = Number(costoInput.value);
    const alerta = alertaInput && alertaInput.value.trim() !== "" ? Number(alertaInput.value) : null;

    if (Number.isNaN(stock) || stock < 0) {
      stockInput.classList.add("input-error");
      mostrarMensaje("El stock inicial debe ser un número igual o mayor a 0.", "error");
      return false;
    }

    if (Number.isNaN(costo) || costo < 0) {
      costoInput.classList.add("input-error");
      mostrarMensaje("El costo unitario debe ser un número igual o mayor a 0.", "error");
      return false;
    }

    if (alerta !== null && (Number.isNaN(alerta) || alerta < 0)) {
      alertaInput.classList.add("input-error");
      mostrarMensaje("El nivel mínimo de alerta debe ser un número igual o mayor a 0.", "error");
      return false;
    }

    return true;
  }

  function esEstadoCritico(item) {
    const stockNum = Number(item.stock ?? item.cantidad ?? 0);
    const alertaNum =
      item.alertaMinima !== null && item.alertaMinima !== undefined
        ? Number(item.alertaMinima)
        : null;

    return (
      item.estado === "Crítico" ||
      (alertaNum !== null && !Number.isNaN(alertaNum) && stockNum < alertaNum)
    );
  }

  function renderizarTabla() {
    if (!tablaInsumos) return;

    if (contadorInsumos) {
      contadorInsumos.textContent = insumos.length;
    }

    if (resumenTabla) {
      resumenTabla.textContent = `Mostrando ${insumos.length ? 1 : 0} a ${insumos.length} de ${insumos.length} entradas`;
    }

    if (insumos.length === 0) {
      tablaInsumos.innerHTML = `
        <tr>
          <td colspan="8" class="empty-row">Aún no hay insumos registrados.</td>
        </tr>`;
      return;
    }

    tablaInsumos.innerHTML = insumos
      .map((item) => {
        const critico = esEstadoCritico(item);
        const stockNum = Number(item.stock ?? item.cantidad ?? 0);
        const claseStock = critico ? "stock-critico" : "";
        const claseEstado = critico ? "critico" : "adecuado";
        const textoEstado = critico ? "Crítico" : "Adecuado";

        return `
          <tr>
            <td>${escaparHTML(item.sku || item.codigo || "")}</td>
            <td>${escaparHTML(item.nombre)}</td>
            <td>${escaparHTML(item.categoria)}</td>
            <td>${escaparHTML(item.proveedor || "Por asignar")}</td>
            <td>
              <span class="stock-numero ${claseStock}">${COP.format(stockNum)}</span>
              <span class="stock-unidad ${claseStock}">${escaparHTML(item.unidad)}</span>
            </td>
            <td>$${COP.format(Number(item.costo))}</td>
            <td>
              <span class="estado ${claseEstado}">${textoEstado}</span>
            </td>
            <td>
              <button type="button" class="btn-delete" data-sku="${escaparHTML(item.sku)}">Eliminar</button>
            </td>
          </tr>
        `;
      })
      .join("");
  }

  function redirigirAInventario() {
    clearTimeout(timeoutRedireccion);
    timeoutRedireccion = setTimeout(() => {
      window.location.href = URL_INVENTARIO;
    }, RETRASO_REDIRECCION_MS);
  }

  if (form) {
    form.addEventListener("submit", async (e) => {
      e.preventDefault();
      if (!validarFormulario()) return;

      const cuerpo = {
        sku: skuInput ? skuInput.value.trim() : "",
        nombre: nombreInput.value.trim(),
        categoria: categoriaInput.value,
        proveedor: proveedorInput ? proveedorInput.value.trim() : "",
        stock: parseFloat(stockInput.value),
        unidad: unidadInput ? unidadInput.value : "Unidades",
        costo: parseFloat(costoInput.value),
        alertaMinima: alertaInput && alertaInput.value.trim() !== "" ? parseFloat(alertaInput.value) : null
      };

      const boton = form.querySelector('[type="submit"]');
      if (boton) boton.disabled = true;
      try {
        const guardado = await window.SammyAPI.http("POST", "/admin/insumos", cuerpo);
        insumos.push(guardado);
        renderizarTabla();
        generarSiguienteSKU();
        const bajo = guardado.estado === "Crítico";
        mostrarMensaje(
          bajo
            ? `Insumo "${guardado.nombre}" guardado con stock bajo. Redirigiendo a Inventario...`
            : `Insumo "${guardado.nombre}" registrado correctamente. Redirigiendo a Inventario...`,
          bajo ? "alerta" : "exito",
          false
        );
        form.reset();
        if (stockInput) stockInput.value = 0;
        redirigirAInventario();
      } catch (error) {
        const detalle = error.fields ? Object.values(error.fields).join(" ") : "";
        mostrarMensaje(detalle || error.message, "error");
        if (boton) boton.disabled = false;
      }
    });
  }

  if (tablaInsumos) {
    tablaInsumos.addEventListener("click", async (e) => {
      const boton = e.target.closest(".btn-delete");
      if (!boton) return;
      const sku = boton.dataset.sku;
      const eliminado = insumos.find((i) => i.sku === sku);
      if (!eliminado) return;
      if (!confirm(`¿Eliminar "${eliminado.nombre}" del inventario? Su historial de consumo se conserva en los reportes.`)) return;
      try {
        await window.SammyAPI.http("DELETE", "/admin/insumos/" + encodeURIComponent(sku));
        insumos = insumos.filter((i) => i.sku !== sku);
        renderizarTabla();
        generarSiguienteSKU();
        mostrarMensaje(`Insumo "${eliminado.nombre}" eliminado.`, "exito");
      } catch (error) {
        mostrarMensaje(error.message, "error");
      }
    });
  }

  if (btnLimpiar && form) {
    btnLimpiar.addEventListener("click", () => {
      clearTimeout(timeoutRedireccion);
      form.reset();
      if (stockInput) stockInput.value = 0;
      limpiarErroresVisuales();
      generarSiguienteSKU();
      if (cajaNuevaCategoria) cajaNuevaCategoria.classList.add("oculto");
      if (mensajeEstado) mensajeEstado.classList.add("oculto");
    });
  }

  if (abrirMenuBtn && sidebar) {
    abrirMenuBtn.addEventListener("click", () => {
      const estaAbierta = sidebar.classList.toggle("abierta");
      abrirMenuBtn.setAttribute("aria-expanded", String(estaAbierta));
    });

    sidebar.querySelectorAll("a").forEach((enlace) => {
      enlace.addEventListener("click", () => {
        if (window.innerWidth <= 768) {
          sidebar.classList.remove("abierta");
          abrirMenuBtn.setAttribute("aria-expanded", "false");
        }
      });
    });

    document.addEventListener("click", (evento) => {
      if (
        window.innerWidth <= 768 &&
        sidebar.classList.contains("abierta") &&
        !sidebar.contains(evento.target) &&
        !abrirMenuBtn.contains(evento.target)
      ) {
        sidebar.classList.remove("abierta");
        abrirMenuBtn.setAttribute("aria-expanded", "false");
      }
    });
  }

  document.querySelectorAll(".sin-destino").forEach((enlace) => {
    enlace.addEventListener("click", (evento) => evento.preventDefault());
  });

  cargarInsumos();
});
