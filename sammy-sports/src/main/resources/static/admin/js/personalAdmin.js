// SAMMY SPORTS - PERSONAL Y NÓMINA
// Trabajadores, producción y adelantos guardados en MySQL (/api/admin/personal).

let empleados = [];
let cantidadAdelantos = 0;
let totalAdelantosGlobal = 0;

let pagina = 1;
const porPagina = 5;

const http = (metodo, ruta, cuerpo) => window.SammyAPI.http(metodo, ruta, cuerpo);
const dinero = (valor) => window.SammyExport.dinero(valor);

const tabla = document.getElementById("tablaPersonal");
const buscar = document.getElementById("buscar");
const trabajador = document.getElementById("trabajador");
const monto = document.getElementById("monto");
const mensaje = document.getElementById("mensaje");

const formTrabajador = document.getElementById("formTrabajador");
const formProduccion = document.getElementById("formProduccion");
const pTrabajador = document.getElementById("pTrabajador");

function avisar(texto, error) {
    mensaje.textContent = texto;
    mensaje.style.color = error ? "#b3261e" : "#0046d5";
}

function textoError(error) {
    const detalle = error && error.fields ? Object.values(error.fields).join(" ") : "";
    return detalle || (error && error.message) || "No fue posible completar la acción.";
}

// Trae todo desde el servidor
async function cargarPersonal() {
    try {
        const r = await http("GET", "/admin/personal");
        empleados = r.items || [];
        cantidadAdelantos = r.cantidadAdelantos || 0;
        totalAdelantosGlobal = Number(r.totalAdelantos) || 0;
    } catch (error) {
        empleados = [];
        avisar(textoError(error), true);
    }
    cargarSelectores();
    actualizarResumen();
    mostrarEmpleados();
}

// Llenar selectores de trabajador (adelantos y producción), conservando la selección
function cargarSelectores() {
    [trabajador, pTrabajador].forEach((select) => {
        const previo = select.value;
        select.innerHTML = "";
        empleados.forEach((empleado) => {
            const opcion = document.createElement("option");
            opcion.value = empleado.id;
            opcion.textContent = empleado.nombre + " (" + empleado.id + ")";
            select.appendChild(opcion);
        });
        if (empleados.some((e) => e.id === previo)) select.value = previo;
    });
}

// Actualizar las tarjetas superiores
function actualizarResumen() {
    document.getElementById("totalPersonal").textContent = empleados.length;
    document.getElementById("totalAdelantos").textContent = dinero(totalAdelantosGlobal);
    document.getElementById("cantidadAdelantos").textContent =
        cantidadAdelantos + (cantidadAdelantos === 1 ? " adelanto pendiente de descontar" : " adelantos pendientes de descontar");
}

function filtrar() {
    const texto = buscar.value.toLowerCase();
    return empleados.filter((e) =>
        e.nombre.toLowerCase().includes(texto) ||
        e.id.toLowerCase().includes(texto) ||
        (e.operacion || "").toLowerCase().includes(texto)
    );
}

// Mostrar tabla
function mostrarEmpleados() {
    const filtrados = filtrar();
    const totalPaginas = Math.max(1, Math.ceil(filtrados.length / porPagina));
    pagina = Math.min(pagina, totalPaginas);

    const inicio = (pagina - 1) * porPagina;
    const visibles = filtrados.slice(inicio, inicio + porPagina);

    tabla.innerHTML = "";

    visibles.forEach((empleado) => {
        const fila = tabla.insertRow();

        const nombre = fila.insertCell();
        nombre.className = "empleado";
        nombre.textContent = empleado.nombre;
        const id = document.createElement("small");
        id.textContent = "ID: " + empleado.id;
        nombre.appendChild(id);

        const operacion = fila.insertCell();
        const etiqueta = document.createElement("span");
        etiqueta.className = "operacion";
        etiqueta.textContent = empleado.operacion;
        operacion.appendChild(etiqueta);

        fila.insertCell().textContent = dinero(empleado.tarifa);
        fila.insertCell().textContent = empleado.unidades;

        const celdaAdelanto = fila.insertCell();
        celdaAdelanto.className = "negativo";
        celdaAdelanto.textContent = Number(empleado.adelantos) > 0 ? "-" + dinero(empleado.adelantos) : dinero(0);

        const total = fila.insertCell();
        total.className = "total";
        total.textContent = dinero(empleado.bruto);

        const acciones = fila.insertCell();
        const boton = document.createElement("button");
        boton.className = "btn-recibo";
        boton.innerHTML = '<i class="bi bi-receipt"></i>';
        boton.title = "Ver comprobante";
        boton.setAttribute("aria-label", "Ver comprobante de " + empleado.nombre);
        boton.onclick = () => {
            location.href = "nominaAdmin.html?id=" + encodeURIComponent(empleado.id);
        };
        acciones.appendChild(boton);

        const baja = document.createElement("button");
        baja.className = "btn-baja";
        baja.innerHTML = '<i class="bi bi-person-dash"></i>';
        baja.title = "Dar de baja";
        baja.setAttribute("aria-label", "Dar de baja a " + empleado.nombre);
        baja.onclick = () => darDeBaja(empleado);
        acciones.appendChild(baja);
    });

    if (visibles.length === 0) {
        const fila = tabla.insertRow();
        const celda = fila.insertCell();
        celda.colSpan = 7;
        celda.textContent = empleados.length === 0
            ? "Todavía no hay trabajadores. Agrega el primero en el formulario de arriba."
            : "No se encontraron empleados.";
    }

    document.getElementById("contador").textContent =
        "Mostrando " + visibles.length + " de " + filtrados.length + " empleados";
    document.getElementById("paginaActual").textContent = pagina;
    document.getElementById("anterior").disabled = pagina === 1;
    document.getElementById("siguiente").disabled = pagina === totalPaginas;
}

async function darDeBaja(empleado) {
    if (!confirm('¿Dar de baja a "' + empleado.nombre + '"? Dejará de aparecer en Personal; su historial se conserva.')) return;
    try {
        await http("DELETE", "/admin/personal/" + encodeURIComponent(empleado.id));
        avisar('"' + empleado.nombre + '" fue dado de baja.');
        await cargarPersonal();
    } catch (error) {
        avisar(textoError(error), true);
    }
}

function marcarCampos(form, campos) {
    form.querySelectorAll(".campo-error").forEach((el) => el.classList.remove("campo-error"));
    Object.keys(campos || {}).forEach((k) => {
        const el = form.querySelector("[data-campo='" + k + "']");
        if (el) el.classList.add("campo-error");
    });
}

// Los campos llevan data-campo con el nombre que usa la API
document.getElementById("tNombre").dataset.campo = "nombre";
document.getElementById("tApellido").dataset.campo = "apellido";
document.getElementById("tOperacion").dataset.campo = "operacion";
document.getElementById("tTarifa").dataset.campo = "tarifa";
document.getElementById("tDocumento").dataset.campo = "documento";
document.getElementById("tTelefono").dataset.campo = "telefono";
document.getElementById("pCantidad").dataset.campo = "cantidad";
document.getElementById("pFecha").dataset.campo = "fecha";
monto.dataset.campo = "monto";

// Agregar trabajador
formTrabajador.addEventListener("submit", async function (e) {
    e.preventDefault();
    const cuerpo = {
        nombre: document.getElementById("tNombre").value.trim(),
        apellido: document.getElementById("tApellido").value.trim(),
        operacion: document.getElementById("tOperacion").value.trim(),
        tarifa: document.getElementById("tTarifa").value,
        documento: document.getElementById("tDocumento").value.trim(),
        telefono: document.getElementById("tTelefono").value.trim()
    };
    const boton = formTrabajador.querySelector('[type="submit"]');
    boton.disabled = true;
    marcarCampos(formTrabajador, {});
    try {
        const creado = await http("POST", "/admin/personal", cuerpo);
        formTrabajador.reset();
        await cargarPersonal();
        pTrabajador.value = creado.id;
        trabajador.value = creado.id;
        avisar('Trabajador "' + creado.nombre + '" agregado con el código ' + creado.id + '.');
    } catch (error) {
        marcarCampos(formTrabajador, error.fields);
        avisar(textoError(error), true);
    } finally {
        boton.disabled = false;
    }
});

// Registrar producción (unidades elaboradas)
formProduccion.addEventListener("submit", async function (e) {
    e.preventDefault();
    if (!pTrabajador.value) {
        avisar("Primero agrega un trabajador.", true);
        return;
    }
    const boton = formProduccion.querySelector('[type="submit"]');
    boton.disabled = true;
    marcarCampos(formProduccion, {});
    try {
        const r = await http("POST", "/admin/personal/" + encodeURIComponent(pTrabajador.value) + "/produccion", {
            cantidad: document.getElementById("pCantidad").value,
            fecha: document.getElementById("pFecha").value
        });
        const quien = empleados.find((x) => x.id === r.id);
        document.getElementById("pCantidad").value = "";
        await cargarPersonal();
        avisar("Se registraron " + r.cantidad + " unidades para " + (quien ? quien.nombre : r.id) + ".");
    } catch (error) {
        marcarCampos(formProduccion, error.fields);
        avisar(textoError(error), true);
    } finally {
        boton.disabled = false;
    }
});

// Registrar un adelanto
document.getElementById("formAdelanto").addEventListener("submit", async function (e) {
    e.preventDefault();
    if (!trabajador.value) {
        avisar("Primero agrega un trabajador.", true);
        return;
    }
    const cantidad = Number(monto.value);
    if (!Number.isFinite(cantidad) || cantidad <= 0) {
        avisar("Ingresa un monto válido.", true);
        return;
    }
    const boton = e.target.querySelector('[type="submit"]');
    boton.disabled = true;
    try {
        await http("POST", "/admin/personal/" + encodeURIComponent(trabajador.value) + "/adelantos", { monto: cantidad });
        monto.value = "";
        await cargarPersonal();
        avisar("Adelanto registrado correctamente.");
    } catch (error) {
        avisar(textoError(error), true);
    } finally {
        boton.disabled = false;
    }
});

// Buscar empleados
buscar.addEventListener("input", function () {
    pagina = 1;
    mostrarEmpleados();
});

// Paginación
document.getElementById("anterior").onclick = function () {
    if (pagina > 1) {
        pagina--;
        mostrarEmpleados();
    }
};

document.getElementById("siguiente").onclick = function () {
    pagina++;
    mostrarEmpleados();
};

// Exportar datos (CSV): todo el personal activo, no solo la página visible
document.getElementById("exportar").onclick = function () {
    if (empleados.length === 0) {
        avisar("No hay trabajadores para exportar.", true);
        return;
    }
    const filas = [
        ["ID", "Empleado", "Documento", "Teléfono", "Operación", "Tarifa por unidad", "Unidades pendientes", "Adelantos pendientes", "Total bruto"],
        ...empleados.map((e) => [
            e.id, e.nombre, e.documento || "", e.telefono || "", e.operacion,
            e.tarifa, e.unidades, e.adelantos, e.bruto
        ])
    ];
    window.SammyExport.csv("personal_sammy_sports_" + window.SammyExport.fechaArchivo() + ".csv", filas);
    avisar("Se exportaron " + empleados.length + " trabajadores a CSV.");
};

// Ejecutar nómina: abrir comprobante del empleado seleccionado
document.getElementById("ejecutar").onclick = function () {
    if (!trabajador.value) {
        avisar("Primero agrega un trabajador.", true);
        return;
    }
    location.href = "nominaAdmin.html?id=" + encodeURIComponent(trabajador.value);
};

// PDF por lote: un comprobante por página de todos los trabajadores con pagos pendientes
document.getElementById("descargarLote").onclick = async function () {
    const boton = this;
    boton.disabled = true;
    try {
        const r = await http("GET", "/admin/personal/comprobantes");
        const items = r.items || [];
        if (items.length === 0) {
            avisar("No hay producción ni adelantos pendientes para generar comprobantes.", true);
            return;
        }
        let secciones = [];
        items.forEach((c, i) => {
            secciones = secciones.concat(window.SammyExport.seccionesComprobante(c, i > 0));
        });
        window.SammyExport.pdf({
            archivo: "comprobantes_nomina_" + window.SammyExport.fechaArchivo() + ".pdf",
            titulo: "Comprobantes de pago - Nómina",
            subtitulo: items.length + (items.length === 1 ? " trabajador" : " trabajadores") + " con pagos pendientes",
            secciones
        });
        avisar("PDF por lote generado con " + items.length + " comprobantes.");
    } catch (error) {
        avisar(textoError(error), true);
    } finally {
        boton.disabled = false;
    }
};

// Menú en celulares
const abrirMenu = document.getElementById("abrirMenu");
const sidebar = document.getElementById("sidebar");

if (abrirMenu && sidebar) {
    abrirMenu.onclick = function () {
        sidebar.classList.toggle("abierta");
    };

    document.addEventListener("click", function (e) {
        if (
            window.innerWidth <= 750 &&
            sidebar.classList.contains("abierta") &&
            !sidebar.contains(e.target) &&
            !abrirMenu.contains(e.target)
        ) {
            sidebar.classList.remove("abierta");
        }
    });
}

// Cargar datos iniciales
cargarPersonal();
