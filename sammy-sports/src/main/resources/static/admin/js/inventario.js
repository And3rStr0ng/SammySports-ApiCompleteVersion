// Inventario conectado a MySQL: GET /api/admin/insumos (el stock es la suma de movimientos)
const URL_REGISTRO = "registrosNuevosInsumos.html";
const COP = new Intl.NumberFormat("es-CO", { maximumFractionDigits: 2 });
let inventario = [];

function escaparHTML(texto) {
    const div = document.createElement("div");
    div.textContent = String(texto ?? "");
    return div.innerHTML;
}

async function cargarInventario() {
    try {
        const r = await window.SammyAPI.http("GET", "/admin/insumos");
        inventario = (r.items || []).map(i => ({
            codigo: i.sku,
            nombre: i.nombre,
            categoria: i.categoria,
            cantidad: Number(i.stock),
            unidad: i.unidad,
            costo: Number(i.costo),
            proveedor: i.proveedor,
            estado: i.estado
        }));
    } catch (e) {
        inventario = [];
        mensaje.textContent = "No se pudo cargar el inventario: " + e.message;
    }
    mostrarInventario();
}

// Elementos del HTML
const busqueda = document.getElementById("busqueda");
const estado = document.getElementById("estado");
const tabla = document.getElementById("tablaInventario");
const contador = document.getElementById("contador");
const paginacion = document.getElementById("paginacion");
const mensaje = document.getElementById("mensaje");
const abrirMenuBtn = document.getElementById("abrirMenu");
const sidebar = document.getElementById("sidebar");

let paginaActual = 1;
const porPagina = 3;

function obtenerFiltrados() {
    const texto = busqueda.value.toLowerCase().trim();

    return inventario.filter(item =>
        (item.nombre.toLowerCase().includes(texto) ||
         item.codigo.toLowerCase().includes(texto)) &&
        (estado.value === "todos" || item.estado === estado.value)
    );
}

function mostrarInventario() {
    const datos = obtenerFiltrados();
    const totalPaginas = Math.max(1, Math.ceil(datos.length / porPagina));

    paginaActual = Math.min(paginaActual, totalPaginas);

    const inicio = (paginaActual - 1) * porPagina;
    const visibles = datos.slice(inicio, inicio + porPagina);

    tabla.innerHTML = visibles.map(item => `
        <tr>
            <td>${escaparHTML(item.codigo)}</td>
            <td>${escaparHTML(item.nombre)}</td>
            <td>${escaparHTML(item.categoria)}</td>
            <td>
                <span class="stock-numero ${item.estado === "Crítico" ? "stock-critico" : ""}">
                    ${COP.format(item.cantidad)}
                </span>
                <span class="stock-unidad ${item.estado === "Crítico" ? "stock-critico" : ""}">
                    ${escaparHTML(item.unidad)}
                </span>
            </td>
            <td>$${COP.format(item.costo)}</td>
            <td>${escaparHTML(item.proveedor)}</td>
            <td>
                <span class="estado ${item.estado === "Crítico" ? "critico" : "adecuado"}">
                    ${escaparHTML(item.estado)}
                </span>
            </td>
        </tr>
    `).join("") || '<tr><td colspan="7">No se encontraron insumos.</td></tr>';

    contador.textContent =
        `Mostrando ${datos.length ? inicio + 1 : 0} a ${Math.min(inicio + porPagina, datos.length)} de ${datos.length} entradas`;

    paginacion.innerHTML = "";

    agregarBoton("‹", paginaActual - 1, paginaActual === 1);

    for (let n = 1; n <= totalPaginas; n++) {
        agregarBoton(n, n, false, n === paginaActual);
    }

    agregarBoton("›", paginaActual + 1, paginaActual === totalPaginas);
}

function agregarBoton(texto, pagina, deshabilitado, activa = false) {
    const boton = document.createElement("button");

    boton.textContent = texto;
    boton.disabled = deshabilitado;

    if (activa) {
        boton.classList.add("activa");
    }

    boton.addEventListener("click", () => {
        paginaActual = pagina;
        mostrarInventario();
    });

    paginacion.appendChild(boton);
}

busqueda.addEventListener("input", () => {
    paginaActual = 1;
    mostrarInventario();
});

estado.addEventListener("change", () => {
    paginaActual = 1;
    mostrarInventario();
});

document.getElementById("registrar").addEventListener("click", () => {
    window.location.href = URL_REGISTRO;
});

document.getElementById("exportar").addEventListener("click", () => {
    const datos = obtenerFiltrados();
    if (datos.length === 0) {
        mensaje.textContent = "No hay insumos para exportar con el filtro actual.";
        return;
    }
    const dinero = window.SammyExport.dinero;
    const criticos = datos.filter(i => i.estado === "Crítico").length;
    const valor = datos.reduce((t, i) => t + i.cantidad * i.costo, 0);
    const filtros = [];
    if (busqueda.value.trim()) filtros.push('búsqueda "' + busqueda.value.trim() + '"');
    if (estado.value !== "todos") filtros.push("estado " + estado.value);

    window.SammyExport.pdf({
        archivo: "inventario_sammy_sports_" + window.SammyExport.fechaArchivo() + ".pdf",
        titulo: "Inventario de insumos",
        subtitulo: filtros.length ? "Filtro: " + filtros.join(", ") : "Inventario completo",
        horizontal: true,
        secciones: [
            {
                titulo: "Resumen",
                resumen: [
                    ["Insumos incluidos", String(datos.length)],
                    ["Con stock crítico", String(criticos)],
                    ["Valor estimado del inventario", dinero(valor)]
                ]
            },
            {
                titulo: "Detalle",
                columnas: ["Código", "Insumo", "Categoría", "Proveedor", "Cantidad", "Unidad", "Costo unitario", "Valor", "Estado"],
                filas: datos.map(i => [i.codigo, i.nombre, i.categoria, i.proveedor, String(i.cantidad), i.unidad,
                    dinero(i.costo), dinero(i.cantidad * i.costo), i.estado])
            }
        ]
    });
    mensaje.textContent = "PDF del inventario generado (" + datos.length + " insumos).";
});

if (abrirMenuBtn && sidebar) {
    abrirMenuBtn.addEventListener("click", () => {
        sidebar.classList.toggle("abierta");
    });

    sidebar.querySelectorAll("a").forEach(enlace => {
        enlace.addEventListener("click", () => {
            if (window.innerWidth <= 750) {
                sidebar.classList.remove("abierta");
            }
        });
    });

    document.addEventListener("click", evento => {
        if (
            window.innerWidth <= 750 &&
            sidebar.classList.contains("abierta") &&
            !sidebar.contains(evento.target) &&
            !abrirMenuBtn.contains(evento.target)
        ) {
            sidebar.classList.remove("abierta");
        }
    });
}

document.querySelectorAll(".sin-destino").forEach(enlace => {
    enlace.addEventListener("click", evento => evento.preventDefault());
});

cargarInventario();
