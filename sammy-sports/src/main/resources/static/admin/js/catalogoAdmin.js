// SAMMY SPORTS - GESTIÓN DE CATÁLOGO (conectado a MySQL por la API)
//
//  GET    /api/admin/productos          lista (incluye ocultos)
//  POST   /api/admin/productos          crear
//  PATCH  /api/admin/productos/{slug}   editar / ocultar / mostrar
//  DELETE /api/admin/productos/{slug}   borrar (409 si ya fue cotizado: se oculta)
//  POST   /api/admin/imagenes           subir una foto (multipart "archivo")
//  GET    /api/categories               categorías para el selector
//
// Lo que se guarda aquí es lo que la tienda (catalogo.html / producto.html) muestra.

let productos = [];
let fotos = [];          // rutas de las fotos del formulario (la primera = principal)
let editando = null;     // slug del producto en edición
let pagina = 1;
const porPagina = 5;

const formulario = document.getElementById("formUniforme");
const tabla = document.getElementById("tablaCatalogo");
const buscador = document.getElementById("buscarCatalogo");
const filtro = document.getElementById("filtroEstado");
const contador = document.getElementById("contador");
const mensaje = document.getElementById("mensaje");
const imagenInput = document.getElementById("imagenUniforme");
const listaFotos = document.getElementById("listaFotos");
const btnGuardar = document.getElementById("guardar");
const API = window.SammyAPI;
const COP = new Intl.NumberFormat("es-CO", { maximumFractionDigits: 0 });

const avisar = (texto) => { mensaje.textContent = texto; };
const urlImagen = (ruta) => (ruta ? "/" + ruta : "https://placehold.co/100x100/e8efff/142238?text=Uniforme");

/* ---------------- Carga inicial ---------------- */

async function cargarCategorias() {
    const select = document.getElementById("categoria");
    try {
        const r = await API.http("GET", "/categories");
        (r.items || []).forEach(c => {
            const op = document.createElement("option");
            op.value = c.slug;
            op.textContent = c.name;
            select.appendChild(op);
        });
    } catch (e) {
        avisar("No se pudieron cargar las categorías: " + e.message);
    }
}

async function cargarProductos() {
    try {
        const r = await API.http("GET", "/admin/productos");
        productos = r.items || [];
    } catch (e) {
        productos = [];
        avisar("No se pudo cargar el catálogo: " + e.message);
    }
    mostrarProductos();
}

/* ---------------- Fotos del formulario ---------------- */

function dibujarFotos() {
    listaFotos.replaceChildren();
    fotos.forEach((ruta, i) => {
        const item = document.createElement("div");
        item.className = "foto-item" + (i === 0 ? " principal" : "");

        const img = document.createElement("img");
        img.src = urlImagen(ruta);
        img.alt = "Foto " + (i + 1);
        item.appendChild(img);

        if (i === 0) {
            const et = document.createElement("span");
            et.className = "foto-etiqueta";
            et.textContent = "Principal";
            item.appendChild(et);
        }

        const acc = document.createElement("div");
        acc.className = "foto-acciones";

        const hacerPrincipal = document.createElement("button");
        hacerPrincipal.type = "button";
        hacerPrincipal.title = "Hacer principal";
        hacerPrincipal.textContent = "★";
        hacerPrincipal.disabled = i === 0;
        hacerPrincipal.onclick = () => { fotos.unshift(fotos.splice(i, 1)[0]); dibujarFotos(); };

        const quitar = document.createElement("button");
        quitar.type = "button";
        quitar.title = "Quitar foto";
        quitar.textContent = "✕";
        quitar.onclick = () => { fotos.splice(i, 1); dibujarFotos(); };

        acc.append(hacerPrincipal, quitar);
        item.appendChild(acc);
        listaFotos.appendChild(item);
    });
}

async function subirArchivo(archivo) {
    const datos = new FormData();
    datos.append("archivo", archivo);
    const res = await fetch("/api/admin/imagenes", { method: "POST", body: datos, credentials: "same-origin" });
    let cuerpo = null;
    try { cuerpo = await res.json(); } catch (_) { /* sin cuerpo */ }
    if (!res.ok) throw new Error((cuerpo && cuerpo.message) || "No se pudo subir la imagen.");
    return cuerpo.path;
}

imagenInput.addEventListener("change", async function () {
    const archivos = Array.from(this.files);
    this.value = "";
    for (const archivo of archivos) {
        if (fotos.length >= 10) { avisar("Máximo 10 fotos por producto."); break; }
        if (!archivo.type.startsWith("image/")) { avisar("Selecciona solo imágenes."); continue; }
        try {
            avisar("Subiendo " + archivo.name + "…");
            fotos.push(await subirArchivo(archivo));
            dibujarFotos();
            avisar("");
        } catch (e) {
            avisar(e.message);
        }
    }
});

/* ---------------- Tabla ---------------- */

function obtenerProductos() {
    const texto = buscador.value.toLowerCase().trim();
    return productos.filter(p => {
        const coincide = p.name.toLowerCase().includes(texto) ||
            p.category.name.toLowerCase().includes(texto) ||
            p.code.toLowerCase().includes(texto);
        const f = filtro.value;
        const coincideEstado =
            f === "todos" ||
            (f === "En Stock" && p.available) ||
            (f === "Sin Stock" && !p.available) ||
            (f === "Oculto" && !p.active);
        return coincide && coincideEstado;
    });
}

function boton(icono, titulo, etiqueta, accion) {
    const b = document.createElement("button");
    b.type = "button";
    b.innerHTML = '<i class="bi ' + icono + '"></i>';
    b.title = titulo;
    b.setAttribute("aria-label", etiqueta);
    b.onclick = accion;
    return b;
}

function mostrarProductos() {
    const filtrados = obtenerProductos();
    const totalPaginas = Math.max(1, Math.ceil(filtrados.length / porPagina));
    pagina = Math.max(1, Math.min(pagina, totalPaginas));
    const inicio = (pagina - 1) * porPagina;
    const visibles = filtrados.slice(inicio, inicio + porPagina);

    tabla.innerHTML = "";

    visibles.forEach(p => {
        const fila = tabla.insertRow();

        const celdaImagen = fila.insertCell();
        const imagen = document.createElement("img");
        imagen.className = "producto-imagen";
        imagen.alt = p.name;
        imagen.src = urlImagen(p.image);
        celdaImagen.appendChild(imagen);

        const detalles = fila.insertCell();
        const nombre = document.createElement("div");
        nombre.className = "producto-nombre";
        nombre.textContent = p.name;
        if (!p.active) {
            const oculto = document.createElement("span");
            oculto.className = "etiqueta-oculto";
            oculto.textContent = "Oculto";
            nombre.appendChild(oculto);
        }
        const categoria = document.createElement("div");
        categoria.className = "producto-categoria";
        categoria.textContent = p.code + " · " + p.category.name;
        detalles.append(nombre, categoria);

        const precio = fila.insertCell();
        precio.className = "producto-precio";
        precio.textContent = "$" + COP.format(p.price);

        const celdaEstado = fila.insertCell();
        const estado = document.createElement("span");
        estado.className = "estado " + (p.available ? "en-stock" : "sin-stock");
        estado.textContent = p.available ? "En Stock" : "Sin Stock";
        celdaEstado.appendChild(estado);

        const acciones = fila.insertCell();
        acciones.className = "acciones-tabla";
        acciones.append(
            boton("bi-pencil-square", "Editar", "Editar " + p.name, () => editarProducto(p.id)),
            boton(p.active ? "bi-eye-slash" : "bi-eye", p.active ? "Ocultar de la tienda" : "Mostrar en la tienda",
                (p.active ? "Ocultar " : "Mostrar ") + p.name, () => cambiarVisibilidad(p)),
            boton("bi-trash", "Eliminar", "Eliminar " + p.name, () => eliminarProducto(p))
        );
    });

    if (visibles.length === 0) {
        const fila = tabla.insertRow();
        const celda = fila.insertCell();
        celda.colSpan = 5;
        celda.textContent = "No se encontraron uniformes.";
    }

    contador.textContent =
        `Mostrando ${filtrados.length ? inicio + 1 : 0} a ` +
        `${Math.min(inicio + porPagina, filtrados.length)} de ${filtrados.length} artículos`;
    document.getElementById("paginaActual").textContent = pagina;
    document.getElementById("anterior").disabled = pagina === 1;
    document.getElementById("siguiente").disabled = pagina === totalPaginas;
}

/* ---------------- Crear / editar ---------------- */

formulario.addEventListener("submit", async function (evento) {
    evento.preventDefault();

    const cuerpo = {
        nombre: document.getElementById("nombre").value.trim(),
        categoria: document.getElementById("categoria").value,
        precio: Number(document.getElementById("precio").value),
        descripcion: document.getElementById("descripcion").value.trim(),
        disponible: document.getElementById("disponibilidad").value === "true",
        activo: document.getElementById("visibilidad").value === "true",
        imagenes: fotos
    };

    if (!cuerpo.nombre || !cuerpo.categoria || !Number.isFinite(cuerpo.precio) || cuerpo.precio <= 0) {
        avisar("Completa nombre, categoría y un precio mayor a 0.");
        return;
    }

    btnGuardar.disabled = true;
    try {
        if (editando === null) {
            await API.http("POST", "/admin/productos", cuerpo);
        } else {
            await API.http("PATCH", "/admin/productos/" + encodeURIComponent(editando), cuerpo);
        }
        const eraNuevo = editando === null;
        limpiarFormulario();
        buscador.value = "";
        filtro.value = "todos";
        await cargarProductos();
        if (eraNuevo) { pagina = 1; mostrarProductos(); }
        avisar("El uniforme fue guardado y ya se refleja en la tienda.");
    } catch (e) {
        const campos = e.fields ? Object.values(e.fields).join(" ") : "";
        avisar(campos || e.message);
    } finally {
        btnGuardar.disabled = false;
    }
});

function editarProducto(slug) {
    const p = productos.find(x => x.id === slug);
    if (!p) return;

    document.getElementById("nombre").value = p.name;
    document.getElementById("categoria").value = p.category.slug;
    document.getElementById("precio").value = Math.round(p.price);
    document.getElementById("descripcion").value = p.description || "";
    document.getElementById("disponibilidad").value = String(p.available);
    document.getElementById("visibilidad").value = String(p.active);
    fotos = [...(p.images || [])];
    dibujarFotos();

    editando = slug;
    btnGuardar.textContent = "Actualizar Uniforme";
    formulario.scrollIntoView({ behavior: "smooth" });
}

async function cambiarVisibilidad(p) {
    try {
        await API.http("PATCH", "/admin/productos/" + encodeURIComponent(p.id), { activo: !p.active });
        await cargarProductos();
        avisar(p.active ? "Producto oculto: ya no aparece en la tienda." : "Producto visible en la tienda.");
    } catch (e) {
        avisar(e.message);
    }
}

async function eliminarProducto(p) {
    if (!confirm("¿Eliminar «" + p.name + "» del catálogo? Si ya fue cotizado, solo podrás ocultarlo.")) return;
    try {
        await API.http("DELETE", "/admin/productos/" + encodeURIComponent(p.id));
        if (editando === p.id) limpiarFormulario();
        await cargarProductos();
        avisar("Uniforme eliminado correctamente.");
    } catch (e) {
        avisar(e.message);
    }
}

function limpiarFormulario() {
    formulario.reset();
    editando = null;
    fotos = [];
    dibujarFotos();
    btnGuardar.textContent = "Guardar Uniforme";
}

formulario.addEventListener("reset", function () {
    editando = null;
    fotos = [];
    dibujarFotos();
    btnGuardar.textContent = "Guardar Uniforme";
});

/* ---------------- Buscador, filtro, paginación ---------------- */

buscador.addEventListener("input", () => { pagina = 1; mostrarProductos(); });
filtro.addEventListener("change", () => { pagina = 1; mostrarProductos(); });
document.getElementById("anterior").onclick = () => { if (pagina > 1) { pagina--; mostrarProductos(); } };
document.getElementById("siguiente").onclick = () => {
    if (pagina < Math.ceil(obtenerProductos().length / porPagina)) { pagina++; mostrarProductos(); }
};

/* ---------------- Exportar CSV ---------------- */

document.getElementById("exportar").onclick = function () {
    const filas = [
        ["Código", "Nombre", "Categoría", "Precio", "Existencia", "En la tienda", "Descripción"],
        ...productos.map(p => [p.code, p.name, p.category.name, p.price,
            p.available ? "En Stock" : "Sin Stock", p.active ? "Visible" : "Oculto", p.description])
    ];
    const csv = filas.map(f => f.map(v => '"' + String(v ?? "").replace(/"/g, '""') + '"').join(",")).join("\r\n");
    const archivo = new Blob(["﻿" + csv], { type: "text/csv;charset=utf-8;" });
    const url = URL.createObjectURL(archivo);
    const enlace = document.createElement("a");
    enlace.href = url;
    enlace.download = "catalogo_sammy_sports.csv";
    enlace.click();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
};

/* ---------------- Menú móvil y arranque ---------------- */

document.getElementById("abrirMenu").onclick = () => document.getElementById("sidebar").classList.toggle("abierta");
document.querySelectorAll(".sin-destino").forEach(a => a.addEventListener("click", e => e.preventDefault()));

cargarCategorias();
cargarProductos();
