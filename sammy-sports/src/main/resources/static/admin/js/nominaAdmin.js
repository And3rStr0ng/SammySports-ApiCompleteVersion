// SAMMY SPORTS - COMPROBANTE DE NÓMINA
// Muestra lo pendiente de pago de un trabajador (producción por destajo - adelantos), desde MySQL.

const parametros = new URLSearchParams(window.location.search);
const idEmpleado = parametros.get("id");

let comprobante = null;

const dinero = (valor) => window.SammyExport.dinero(valor);

function mostrarAviso(texto) {
    const caja = document.querySelector(".comprobante");
    caja.textContent = texto;
    caja.style.padding = "32px";
    document.getElementById("imprimir").disabled = true;
    document.getElementById("descargarPdf").disabled = true;
}

async function mostrarComprobante() {
    if (!idEmpleado) {
        mostrarAviso("Selecciona un trabajador desde Personal para ver su comprobante.");
        return;
    }

    try {
        comprobante = await window.SammyAPI.http("GET", "/admin/personal/" + encodeURIComponent(idEmpleado) + "/comprobante");
    } catch (error) {
        mostrarAviso(error.status === 404
            ? "No se encontró el empleado seleccionado."
            : (error.message || "No fue posible cargar el comprobante."));
        return;
    }

    // NIT de la empresa: sale de Configuración (si ya se guardó)
    window.SammyAPI.http("GET", "/admin/configuracion").then(cfg => {
        if (cfg && cfg.nit) document.getElementById("nitEmpresa").textContent = cfg.nit;
    }).catch(() => {});

    document.getElementById("nombreEmpleado").textContent = comprobante.nombre;
    document.getElementById("idEmpleado").textContent = comprobante.id;
    document.getElementById("cargoEmpleado").textContent = comprobante.cargo;
    document.getElementById("periodo").textContent =
        "Pendiente de pago al " + new Date().toLocaleDateString("es-CO", { day: "numeric", month: "long", year: "numeric" });

    // Ingresos por producción
    const tabla = document.getElementById("tablaIngresos");
    tabla.innerHTML = "";
    (comprobante.productos || []).forEach((producto) => {
        const fila = tabla.insertRow();
        fila.insertCell().textContent = producto.nombre;
        fila.insertCell().textContent = producto.cantidad;
        fila.insertCell().textContent = dinero(producto.tarifa);
        fila.insertCell().textContent = dinero(producto.subtotal);
    });
    if (!comprobante.productos || comprobante.productos.length === 0) {
        const fila = tabla.insertRow();
        const celda = fila.insertCell();
        celda.colSpan = 4;
        celda.textContent = "Sin producción pendiente de pago. Regístrala en Personal.";
    }

    // Deducciones y adelantos
    const lista = document.getElementById("listaDeducciones");
    lista.innerHTML = "";
    (comprobante.deducciones || []).forEach((deduccion) => {
        const fila = document.createElement("div");
        fila.className = "deduccion-fila";

        const nombre = document.createElement("span");
        nombre.textContent = deduccion.nombre;

        const monto = document.createElement("strong");
        monto.className = "rojo";
        monto.textContent = "-" + dinero(deduccion.monto);

        fila.append(nombre, monto);
        lista.appendChild(fila);
    });
    if (!comprobante.deducciones || comprobante.deducciones.length === 0) {
        lista.textContent = "No hay deducciones registradas.";
    }

    document.getElementById("totalBruto").textContent = dinero(comprobante.totalIngresos);
    document.getElementById("resumenIngresos").textContent = dinero(comprobante.totalIngresos);
    document.getElementById("resumenDeducciones").textContent = "-" + dinero(comprobante.totalDeducciones);
    document.getElementById("netoPagar").textContent = dinero(comprobante.neto);
}

// Descargar el comprobante como PDF real
document.getElementById("descargarPdf").addEventListener("click", function () {
    if (!comprobante) return;
    window.SammyExport.pdf({
        archivo: "comprobante_" + comprobante.id + "_" + window.SammyExport.fechaArchivo() + ".pdf",
        titulo: "Comprobante de pago",
        subtitulo: "Sammy Sports · División de Manufactura y Producción",
        secciones: window.SammyExport.seccionesComprobante(comprobante, false)
    });
});

// Imprimir en papel
document.getElementById("imprimir").addEventListener("click", function () {
    window.print();
});

mostrarComprobante();
