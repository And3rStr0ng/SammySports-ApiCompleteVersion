// SAMMY SPORTS - REPORTES Y FINANZAS (todo sale de MySQL, nada de datos de ejemplo)
//
//  GET    /api/admin/reportes/resumen?meses=3|6|12   KPIs, meses, últimos gastos, insumos consumidos
//  GET    /api/admin/gastos?desde&hasta              gastos operativos del periodo
//  GET    /api/admin/gastos/categorias               categorías para registrar un gasto
//  POST   /api/admin/gastos  |  DELETE /api/admin/gastos/{id}
//  GET    /api/admin/consumos?desde&hasta            detalle de insumos consumidos (para el CSV)
//
//  Ingresos  = pagos cobrados (no anulados)
//  Gastos    = gastos operativos + nómina devengada + insumos consumidos (al costo)
//  Ganancias = Ingresos - Gastos

const $ = id => document.getElementById(id);
const API = window.SammyAPI;
const dinero = n => (Number(n) < 0 ? "-$" : "$") + Math.abs(Number(n)).toLocaleString("es-CO", { maximumFractionDigits: 0 });
const compacto = n => n >= 1e6 ? (n / 1e6).toLocaleString("es-CO", { maximumFractionDigits: 1 }) + " M"
    : n >= 1e3 ? Math.round(n / 1e3) + "k" : String(Math.round(n));

let datos = null;          // último resumen cargado
let verTodos = false;      // lista de gastos expandida
let categoriasGasto = null;

const mensaje = $("mensaje");
let temporizador;

function avisar(texto) {
    mensaje.textContent = texto;
    clearTimeout(temporizador);
    temporizador = setTimeout(() => (mensaje.textContent = ""), 4500);
}

const hoy = () => {
    const d = new Date();
    return d.getFullYear() + "-" + String(d.getMonth() + 1).padStart(2, "0") + "-" + String(d.getDate()).padStart(2, "0");
};

/* ---------------- Carga ---------------- */

async function cargar() {
    try {
        datos = await API.http("GET", "/admin/reportes/resumen?meses=" + encodeURIComponent($("periodo").value));
    } catch (e) {
        datos = null;
        avisar("No se pudo cargar el reporte: " + e.message);
        return;
    }
    mostrarIndicadores();
    mostrarGrafica();
    await mostrarGastos();
    mostrarInsumos();
    mostrarDocumentos();
}

/* ---------------- Indicadores ---------------- */

function mostrarIndicadores() {
    const t = datos.totales;
    $("kpiIngresos").textContent = dinero(t.ingresos);
    $("kpiGanancias").textContent = dinero(t.ganancias);
    $("kpiGastos").textContent = dinero(t.gastos);
    $("kpiGanancias").classList.toggle("rep-rojo", Number(t.ganancias) < 0);
    $("kpiGastosNota").textContent =
        "Operativos " + dinero(t.gastosOperativos) + " · Nómina " + dinero(t.nomina) + " · Insumos " + dinero(t.insumos);
}

/* ---------------- Gráfica (escala automática) ---------------- */

function maximoRedondo(v) {
    if (v <= 0) return 100000;
    const potencia = Math.pow(10, Math.floor(Math.log10(v)));
    return Math.ceil(v / potencia * 2) / 2 * potencia;   // 1, 1.5, 2, 2.5 ... x 10^n
}

function mostrarGrafica() {
    const grafica = $("grafica");
    const maximo = maximoRedondo(Math.max(0, ...datos.meses.flatMap(m => [Number(m.ingresos), Number(m.gastos)])));
    grafica.innerHTML = "";

    [0, 0.25, 0.5, 0.75, 1].forEach(f => {
        const eje = document.createElement("span");
        eje.className = "rep-eje";
        eje.style.bottom = `calc(28px + (100% - 28px) * ${f})`;
        eje.textContent = f === 0 ? "0" : compacto(maximo * f);
        grafica.appendChild(eje);
    });

    datos.meses.forEach(m => {
        const barra = document.createElement("div");
        barra.className = "rep-barra";
        barra.title = `${m.etiqueta} ${m.mes.slice(0, 4)}: ingresos ${dinero(m.ingresos)}, gastos ${dinero(m.gastos)}`;

        const gastos = document.createElement("div");
        gastos.className = "rep-barra-gastos";
        gastos.style.height = (Number(m.gastos) / maximo) * 100 + "%";

        const ingresos = document.createElement("div");
        ingresos.className = "rep-barra-ingresos";
        ingresos.style.height = (Number(m.ingresos) / maximo) * 100 + "%";

        const etiqueta = document.createElement("span");
        etiqueta.className = "rep-mes";
        etiqueta.textContent = m.etiqueta;

        barra.append(gastos, ingresos, etiqueta);
        grafica.appendChild(barra);
    });
}

/* ---------------- Gastos operativos ---------------- */

function filaLista(icono, titulo, detalle, monto, alQuitar) {
    const li = document.createElement("li");
    li.className = "rep-gasto";

    const ic = document.createElement("span");
    ic.className = "rep-gasto-icono";
    ic.innerHTML = `<i class="bi ${icono}"></i>`;

    const texto = document.createElement("div");
    const b = document.createElement("b");
    b.textContent = titulo;
    const small = document.createElement("small");
    small.textContent = detalle;
    texto.append(b, small);

    const m = document.createElement("strong");
    m.textContent = dinero(monto);

    li.append(ic, texto, m);

    if (alQuitar) {
        const q = document.createElement("button");
        q.type = "button";
        q.className = "rep-quitar";
        q.title = "Eliminar gasto";
        q.setAttribute("aria-label", "Eliminar gasto " + titulo);
        q.innerHTML = '<i class="bi bi-trash"></i>';
        q.onclick = alQuitar;
        li.appendChild(q);
    }
    return li;
}

function vacio(lista, texto) {
    const li = document.createElement("li");
    li.className = "rep-vacio";
    li.textContent = texto;
    lista.appendChild(li);
}

const ICONOS_GASTO = { "Logística": "bi-truck", "Mantenimiento": "bi-tools", "Marketing": "bi-megaphone", "Software": "bi-window", "Servicios": "bi-lightning-charge" };

async function mostrarGastos() {
    const lista = $("listaGastos");
    lista.innerHTML = "";
    let gastos = datos.ultimosGastos;

    if (verTodos) {
        try {
            gastos = (await API.http("GET", `/admin/gastos?desde=${datos.desde}&hasta=${datos.hasta}`)).items
                .map(g => ({ id: g.id, titulo: g.concepto, detalle: g.categoria, monto: g.monto, fecha: g.fecha }));
        } catch (e) {
            avisar("No se pudieron cargar los gastos: " + e.message);
        }
    }

    if (!gastos.length) vacio(lista, "Aún no hay gastos operativos registrados en este periodo.");
    gastos.forEach(g => lista.appendChild(
        filaLista(ICONOS_GASTO[g.detalle] || "bi-receipt", g.titulo, g.detalle + " · " + g.fecha, g.monto, () => quitarGasto(g))));

    $("verGastos").firstChild.textContent = verTodos ? "Ver solo los últimos " : "Ver Todos los Gastos ";
}

async function quitarGasto(g) {
    if (!confirm("¿Eliminar el gasto «" + g.titulo + "» por " + dinero(g.monto) + "?")) return;
    try {
        await API.http("DELETE", "/admin/gastos/" + encodeURIComponent(g.id));
        await cargar();
        avisar("Gasto eliminado.");
    } catch (e) {
        avisar(e.message);
    }
}

$("verGastos").onclick = async e => {
    e.preventDefault();
    verTodos = !verTodos;
    if (datos) await mostrarGastos();
};

/* ---------------- Insumos consumidos ---------------- */

function mostrarInsumos() {
    const lista = $("listaInsumos");
    lista.innerHTML = "";
    if (!datos.insumos.length) vacio(lista, "Aún no hay consumo de insumos en este periodo.");
    datos.insumos.slice(0, 6).forEach(i => lista.appendChild(
        filaLista("bi-box-seam", i.nombre,
            Number(i.cantidad).toLocaleString("es-CO", { maximumFractionDigits: 2 }) + " " + i.unidad, i.costo)));
}

/* ---------------- Registrar gasto ---------------- */

const dlg = $("dlgGasto");

$("nuevoGasto").onclick = async () => {
    if (!categoriasGasto) {
        try {
            categoriasGasto = (await API.http("GET", "/admin/gastos/categorias")).items || [];
        } catch (e) {
            avisar("No se pudieron cargar las categorías: " + e.message);
            return;
        }
        const sel = $("gCategoria");
        categoriasGasto.forEach(c => {
            const op = document.createElement("option");
            op.value = op.textContent = c;
            sel.appendChild(op);
        });
    }
    $("formGasto").reset();
    $("gFecha").value = hoy();
    $("gFecha").max = hoy();
    $("gError").hidden = true;
    dlg.showModal();
};

$("gCancelar").onclick = () => dlg.close();

$("formGasto").addEventListener("submit", async e => {
    e.preventDefault();
    const error = $("gError");
    const boton = $("gGuardar");
    boton.disabled = true;
    try {
        await API.http("POST", "/admin/gastos", {
            concepto: $("gConcepto").value.trim(),
            categoria: $("gCategoria").value,
            monto: Number($("gMonto").value),
            fecha: $("gFecha").value
        });
        dlg.close();
        await cargar();
        avisar("Gasto guardado: ya cuenta en los reportes.");
    } catch (err) {
        error.textContent = (err.fields ? Object.values(err.fields).join(" ") : "") || err.message;
        error.hidden = false;
    } finally {
        boton.disabled = false;
    }
});

/* ---------------- Descargas CSV (generadas con lo guardado) ---------------- */

function descargarCSV(nombre, filas) {
    window.SammyExport.csv(nombre, filas);
}

const csvResumen = () => descargarCSV(`resumen_mensual_${datos.desde}_a_${datos.hasta}.csv`, [
    ["Mes", "Ingresos", "Gastos operativos", "Nómina", "Insumos consumidos", "Gastos totales", "Ganancias", "Compras de material (informativo)"],
    ...datos.meses.map(m => [m.mes, m.ingresos, m.gastosOperativos, m.nomina, m.insumos, m.gastos, m.utilidad, m.compras])
]);

const DESCARGAS = [
    { nombre: "Resumen mensual (ingresos y gastos)", archivo: "resumen_mensual.csv", accion: async () => csvResumen() },
    {
        nombre: "Insumos consumidos (detalle)", archivo: "insumos_consumidos.csv", accion: async () => {
            const r = (await API.http("GET", `/admin/consumos?desde=${datos.desde}&hasta=${datos.hasta}`)).items;
            descargarCSV(`insumos_consumidos_${datos.desde}_a_${datos.hasta}.csv`, [
                ["Fecha", "Hora", "Material", "Pedido", "Cantidad", "Unidad", "Costo unitario", "Costo total", "Nota"],
                ...r.map(c => [c.fecha, c.hora, c.nombre, c.pedidoId || "General", c.cantidad, c.unidad, c.costoUnitario, c.costoTotal, c.nota])
            ]);
        }
    },
    {
        nombre: "Gastos operativos (detalle)", archivo: "gastos_operativos.csv", accion: async () => {
            const r = (await API.http("GET", `/admin/gastos?desde=${datos.desde}&hasta=${datos.hasta}`)).items;
            descargarCSV(`gastos_operativos_${datos.desde}_a_${datos.hasta}.csv`, [
                ["Fecha", "Concepto", "Categoría", "Monto"],
                ...r.map(g => [g.fecha, g.concepto, g.categoria, g.monto])
            ]);
        }
    }
];

function mostrarDocumentos() {
    const cuerpo = $("listaReportes");
    cuerpo.innerHTML = "";

    DESCARGAS.forEach(d => {
        const fila = cuerpo.insertRow();

        const celda = fila.insertCell();
        const doc = document.createElement("span");
        doc.className = "rep-doc";
        doc.innerHTML = '<i class="bi bi-file-earmark-spreadsheet-fill"></i>';
        doc.append(d.nombre);
        celda.appendChild(doc);

        const accion = fila.insertCell();
        accion.className = "rep-der";
        const boton = document.createElement("button");
        boton.className = "rep-descargar";
        boton.innerHTML = '<i class="bi bi-download"></i>';
        boton.setAttribute("aria-label", "Descargar " + d.nombre);
        boton.onclick = async () => {
            try {
                await d.accion();
                avisar("Descargado: " + d.nombre);
            } catch (e) {
                avisar("No se pudo descargar: " + e.message);
            }
        };
        accion.appendChild(boton);
    });
}

/* ---------------- Botones de arriba ---------------- */

$("exportar").onclick = () => {
    if (!datos) return avisar("Aún no hay datos cargados.");
    csvResumen();
    avisar("CSV exportado correctamente.");
};
$("imprimir").onclick = () => window.print();
$("exportarPdf").onclick = async () => {
    if (!datos) return avisar("Aún no hay datos cargados.");
    const boton = $("exportarPdf");
    boton.disabled = true;
    try {
        const dinero = window.SammyExport.dinero;
        const [consumos, gastos] = await Promise.all([
            API.http("GET", `/admin/consumos?desde=${datos.desde}&hasta=${datos.hasta}`),
            API.http("GET", `/admin/gastos?desde=${datos.desde}&hasta=${datos.hasta}`)
        ]);
        const suma = k => datos.meses.reduce((t, m) => t + Number(m[k] || 0), 0);
        window.SammyExport.pdf({
            archivo: `reporte_${datos.desde}_a_${datos.hasta}.pdf`,
            titulo: "Reporte financiero",
            subtitulo: `Periodo ${datos.desde} a ${datos.hasta}`,
            horizontal: true,
            secciones: [
                {
                    titulo: "Totales del periodo",
                    resumen: [
                        ["Ingresos", dinero(suma("ingresos"))],
                        ["Gastos totales", dinero(suma("gastos"))],
                        ["Ganancias", dinero(suma("utilidad"))]
                    ]
                },
                {
                    titulo: "Resumen mensual",
                    columnas: ["Mes", "Ingresos", "Gastos operativos", "Nómina", "Insumos consumidos", "Gastos totales", "Ganancias"],
                    filas: datos.meses.map(m => [m.mes, dinero(m.ingresos), dinero(m.gastosOperativos), dinero(m.nomina),
                        dinero(m.insumos), dinero(m.gastos), dinero(m.utilidad)])
                },
                {
                    titulo: "Gastos operativos (detalle)",
                    salto: true,
                    columnas: ["Fecha", "Concepto", "Categoría", "Monto"],
                    filas: (gastos.items || []).map(g => [g.fecha, g.concepto, g.categoria, dinero(g.monto)])
                },
                {
                    titulo: "Insumos consumidos (detalle)",
                    columnas: ["Fecha", "Material", "Pedido", "Cantidad", "Costo total"],
                    filas: (consumos.items || []).map(c => [c.fecha, c.nombre, c.pedidoId || "General",
                        c.cantidad + " " + c.unidad, dinero(c.costoTotal)])
                }
            ]
        });
        avisar("PDF del reporte generado.");
    } catch (e) {
        avisar("No se pudo generar el PDF: " + e.message);
    } finally {
        boton.disabled = false;
    }
};
$("cierreCaja").onclick = () => (location.href = "cierreCaja.html");
$("periodo").onchange = () => { verTodos = false; cargar(); };

/* ---------------- Menú en celulares ---------------- */

const abrirMenu = $("abrirMenu");
const sidebar = $("sidebar");
abrirMenu.onclick = () => sidebar.classList.toggle("abierta");
document.addEventListener("click", e => {
    if (window.innerWidth <= 750 && sidebar.classList.contains("abierta") &&
        !sidebar.contains(e.target) && !abrirMenu.contains(e.target)) {
        sidebar.classList.remove("abierta");
    }
});

cargar();
