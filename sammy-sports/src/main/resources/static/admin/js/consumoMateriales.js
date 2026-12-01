// SAMMY SPORTS - CONSUMO DE MATERIALES

const $ = id => document.getElementById(id);
const dinero = n => "$" + Number(n).toLocaleString("es-CO", { maximumFractionDigits: 0 });
const numero = n => Number(n).toLocaleString("es-CO", { maximumFractionDigits: 2 });
// Fecha de hoy en hora local (toISOString usa UTC y de noche daria el dia siguiente)
const hoy = () => {
    const d = new Date();
    return d.getFullYear() + "-" + String(d.getMonth() + 1).padStart(2, "0") + "-" + String(d.getDate()).padStart(2, "0");
};

// Datos en MySQL:
//   GET  /api/admin/insumos             materiales y stock (suma de movimientos)
//   GET  /api/admin/consumos?fecha=...  consumo de un dia
//   POST /api/admin/consumos            registrar (descuenta stock, guarda costo del momento)
//   DELETE /api/admin/consumos/{id}     corregir un error (el stock vuelve solo)
const API = window.SammyAPI;

let insumos = [];
let consumos = [];
let pedidos = [];

const mensaje = $("mensaje");
let temporizador;

function avisar(texto) {
    mensaje.textContent = texto;
    clearTimeout(temporizador);
    temporizador = setTimeout(() => (mensaje.textContent = ""), 4000);
}

function el(etiqueta, clase, texto) {
    const nodo = document.createElement(etiqueta);
    if (clase) nodo.className = clase;
    if (texto !== undefined) nodo.textContent = texto;
    return nodo;
}

// ===== Carga desde la API =====
async function cargarInsumos() {
    try {
        insumos = (await API.http("GET", "/admin/insumos")).items || [];
    } catch (error) {
        insumos = [];
        avisar("No se pudieron cargar los materiales: " + error.message);
    }
    llenarMateriales();
}

async function cargarConsumos() {
    try {
        consumos = (await API.http("GET", "/admin/consumos?fecha=" + encodeURIComponent($("fechaVer").value))).items || [];
    } catch (error) {
        consumos = [];
        avisar("No se pudo cargar el consumo: " + error.message);
    }
    mostrar();
}

// ===== Selectores =====
function llenarMateriales() {
    const sel = $("material");
    const actual = sel.value;
    sel.innerHTML = "";

    insumos.forEach(i => {
        const op = el("option", "", `${i.nombre} (${numero(i.stock)} ${i.unidad})`);
        op.value = i.sku;
        sel.appendChild(op);
    });

    if (actual && insumos.some(i => i.sku === actual)) sel.value = actual;
    actualizarInfo();
}

function actualizarInfo() {
    const insumo = insumos.find(i => i.sku === $("material").value);
    $("unidadTxt").textContent = insumo ? "(" + insumo.unidad + ")" : "";
    $("infoStock").textContent = insumo
        ? "Disponible: " + numero(insumo.stock) + " " + insumo.unidad
        : "No hay materiales en el inventario.";
}

async function llenarPedidos() {
    try {
        pedidos = window.PedidosAPI ? await window.PedidosAPI.listar() : [];
    } catch (error) {
        pedidos = [];
    }

    pedidos.filter(p => p.estado !== "entregado").forEach(p => {
        const op = el("option", "", `${p.id} · ${p.cliente}`);
        op.value = p.id;
        $("pedido").appendChild(op);
    });
}

// ===== Tabla y resúmenes =====
function mostrar() {
    const delDia = consumos;
    const cuerpo = $("tablaConsumo");
    cuerpo.innerHTML = "";

    if (delDia.length === 0) {
        const celda = cuerpo.insertRow().insertCell();
        celda.colSpan = 6;
        celda.className = "con-vacio";
        celda.textContent = "No hay consumo registrado en esta fecha.";
    }

    delDia.forEach(c => {
        const fila = cuerpo.insertRow();
        fila.insertCell().textContent = c.hora;

        const material = fila.insertCell();
        material.appendChild(el("strong", "", c.nombre));
        if (c.nota) material.appendChild(el("small", "", c.nota));

        fila.insertCell().textContent = c.pedidoId || "General";

        const cantidad = fila.insertCell();
        cantidad.className = "con-der";
        cantidad.textContent = numero(c.cantidad) + " " + c.unidad;

        const costo = fila.insertCell();
        costo.className = "con-der";
        costo.textContent = dinero(c.costoTotal);

        const acciones = fila.insertCell();
        acciones.className = "con-der";
        const borrar = el("button", "con-borrar");
        borrar.type = "button";
        borrar.innerHTML = '<i class="bi bi-trash"></i>';
        borrar.title = "Eliminar y devolver al inventario";
        borrar.setAttribute("aria-label", "Eliminar consumo de " + c.nombre);
        borrar.onclick = () => eliminar(c.id);
        acciones.appendChild(borrar);
    });

    // Indicadores
    const porMaterial = {};
    delDia.forEach(c => {
        const m = porMaterial[c.sku] || (porMaterial[c.sku] = { nombre: c.nombre, unidad: c.unidad, cantidad: 0, costo: 0 });
        m.cantidad += c.cantidad;
        m.costo += c.costoTotal;
    });

    $("kRegistros").textContent = delDia.length;
    $("kMateriales").textContent = Object.keys(porMaterial).length;
    $("kCosto").textContent = dinero(delDia.reduce((s, c) => s + c.costoTotal, 0));

    const lista = $("listaResumen");
    lista.innerHTML = "";

    if (!Object.keys(porMaterial).length) {
        lista.appendChild(el("li", "con-vacio", "Sin consumo en esta fecha."));
    }

    Object.values(porMaterial).forEach(m => {
        const li = el("li");
        const izquierda = el("div");
        izquierda.append(el("strong", "", m.nombre), el("small", "", numero(m.cantidad) + " " + m.unidad));
        li.append(izquierda, el("strong", "", dinero(m.costo)));
        lista.appendChild(li);
    });
}

// ===== Registrar =====
$("material").addEventListener("change", actualizarInfo);

$("formConsumo").addEventListener("submit", async e => {
    e.preventDefault();
    const error = $("errorConsumo");
    const insumo = insumos.find(i => i.sku === $("material").value);
    const cantidad = Number($("cantidad").value);
    const fecha = $("fecha").value;

    const fallar = texto => {
        error.textContent = texto;
        error.hidden = false;
    };

    if (!insumo) return fallar("Selecciona un material.");
    if (!fecha) return fallar("Selecciona la fecha.");
    if (!Number.isFinite(cantidad) || cantidad <= 0) return fallar("Ingresa una cantidad mayor a 0.");
    if (cantidad > Number(insumo.stock)) {
        return fallar("No hay suficiente stock: disponible " + numero(insumo.stock) + " " + insumo.unidad + ".");
    }

    error.hidden = true;
    const boton = e.target.querySelector('[type="submit"]');
    if (boton) boton.disabled = true;

    try {
        const r = await API.http("POST", "/admin/consumos", {
            sku: insumo.sku,
            cantidad,
            fecha,
            pedidoId: $("pedido").value,
            nota: $("nota").value.trim()
        });

        $("cantidad").value = "";
        $("nota").value = "";
        $("fechaVer").value = fecha;

        await cargarInsumos();
        await cargarConsumos();

        avisar(r.estado === "Crítico"
            ? "Consumo registrado. Atención: " + insumo.nombre + " quedó en nivel crítico."
            : "Consumo registrado y descontado del inventario.");
    } catch (err) {
        const detalle = err.fields ? Object.values(err.fields).join(" ") : "";
        fallar(detalle || err.message);
    } finally {
        if (boton) boton.disabled = false;
    }
});

// ===== Eliminar (devuelve el stock) =====
async function eliminar(id) {
    const registro = consumos.find(c => c.id === id);
    if (!registro) return;
    if (!confirm("¿Eliminar este consumo? Se devolverán " + numero(registro.cantidad) + " " + registro.unidad + " al inventario.")) return;

    try {
        await API.http("DELETE", "/admin/consumos/" + encodeURIComponent(id));
        await cargarInsumos();
        await cargarConsumos();
        avisar("Consumo eliminado y stock devuelto.");
    } catch (err) {
        avisar(err.message);
    }
}

$("fechaVer").addEventListener("change", cargarConsumos);

// ===== Exportar CSV (todo el historial guardado) =====
$("exportar").addEventListener("click", async () => {
    let todos = [];
    try {
        todos = (await API.http("GET", "/admin/consumos?desde=2000-01-01&hasta=" + hoy())).items || [];
    } catch (error) {
        avisar("No se pudo exportar: " + error.message);
        return;
    }
    const filas = [
        ["Fecha", "Hora", "Material", "Pedido", "Cantidad", "Unidad", "Costo Unitario", "Costo Total", "Nota"],
        ...todos.map(c => [c.fecha, c.hora, c.nombre, c.pedidoId || "General", c.cantidad, c.unidad, c.costoUnitario, c.costoTotal, c.nota])
    ];

    const csv = filas.map(f => f.map(v => '"' + String(v).replace(/"/g, '""') + '"').join(",")).join("\r\n");
    const url = URL.createObjectURL(new Blob(["\uFEFF" + csv], { type: "text/csv;charset=utf-8;" }));
    const enlace = document.createElement("a");

    enlace.href = url;
    enlace.download = "consumo_materiales_sammy_sports.csv";
    enlace.click();

    setTimeout(() => URL.revokeObjectURL(url), 1000);
});

// ===== Menú en celulares =====
const abrirMenu = $("abrirMenu");
const sidebar = $("sidebar");

abrirMenu.onclick = () => sidebar.classList.toggle("abierta");

document.addEventListener("click", e => {
    if (
        window.innerWidth <= 750 &&
        sidebar.classList.contains("abierta") &&
        !sidebar.contains(e.target) &&
        !abrirMenu.contains(e.target)
    ) {
        sidebar.classList.remove("abierta");
    }
});

// ===== Inicio =====
$("fecha").value = hoy();
$("fechaVer").value = hoy();
cargarInsumos();
cargarConsumos();
llenarPedidos();
