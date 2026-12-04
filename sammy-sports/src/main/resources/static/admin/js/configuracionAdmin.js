// SAMMY SPORTS - CONFIGURACIÓN

const formulario = document.getElementById("formConfiguracion");
const mensaje = document.getElementById("mensaje");
const fotoArchivo = document.getElementById("fotoArchivo");
const fotoVista = document.getElementById("fotoVista");

const campos = [
    "nombre", "telefono", "correo",
    "idioma", "moneda", "stock",
    "pedidos", "resumen", "nit",
    "representante", "direccion", "dosFactores"
];

const fotoPredeterminada = fotoVista.src;
let fotoRuta = "";        // ruta guardada en MySQL (uploads/...) o "" = foto por defecto
let guardados = null;     // última configuración leída/guardada (para "Cancelar")
const API = window.SammyAPI;

const urlFoto = ruta => (ruta ? "/" + ruta : fotoPredeterminada);

// Aviso visible (arriba a la derecha) además de la línea del final de la página
let temporizadorAviso = null;
function avisar(texto, esError) {
    mensaje.textContent = texto;
    let toast = document.getElementById("toastConfig");
    if (!toast) {
        toast = document.createElement("div");
        toast.id = "toastConfig";
        toast.setAttribute("role", "status");
        document.body.appendChild(toast);
    }
    toast.textContent = texto;
    toast.className = "toast-config " + (esError ? "toast-error" : "toast-ok");
    clearTimeout(temporizadorAviso);
    temporizadorAviso = setTimeout(() => toast.classList.add("toast-oculto"), esError ? 7000 : 3500);
}

// Marca en rojo los campos que el servidor rechazó
function marcarCampos(fields) {
    document.querySelectorAll(".campo-error").forEach(el => el.classList.remove("campo-error"));
    Object.keys(fields || {}).forEach(k => {
        const el = document.getElementById(k === "dosFactores" ? "dosFactores" : k);
        if (el) el.classList.add("campo-error");
    });
    const primero = document.querySelector(".campo-error");
    if (primero && primero.scrollIntoView) primero.scrollIntoView({ block: "center", behavior: "smooth" });
}
formulario.addEventListener("input", e => e.target.classList && e.target.classList.remove("campo-error"));

// Leer los datos actuales del formulario
function obtenerDatos() {
    const datos = {};

    campos.forEach(id => {
        const elemento = document.getElementById(id);
        datos[id] = elemento.type === "checkbox" ? elemento.checked : elemento.value;
    });

    datos.foto = fotoRuta;
    datos.actual = document.getElementById("actual").value;
    datos.nueva = document.getElementById("nueva").value;
    return datos;
}

// Mostrar datos en el formulario
function mostrarDatos(datos) {
    campos.forEach(id => {
        const elemento = document.getElementById(id);

        if (datos[id] !== undefined && datos[id] !== null) {
            if (elemento.type === "checkbox") {
                elemento.checked = datos[id];
            } else {
                elemento.value = datos[id];
            }
        }
    });

    fotoRuta = datos.foto || "";
    fotoVista.src = urlFoto(fotoRuta);
}

// Cargar configuración guardada en MySQL
async function cargarConfiguracion() {
    try {
        guardados = await API.http("GET", "/admin/configuracion");
        mostrarDatos(guardados);
    } catch (error) {
        avisar("No se pudo cargar la configuración: " + error.message, true);
    }
}

// Subir la foto en cuanto se elige (se asocia al perfil al pulsar "Guardar Cambios")
fotoArchivo.addEventListener("change", async function () {
    const archivo = fotoArchivo.files[0];

    if (!archivo) return;

    if (!archivo.type.startsWith("image/")) {
        avisar("Selecciona un archivo de imagen.", true);
        return;
    }

    if (archivo.size > 2 * 1024 * 1024) {
        avisar("La imagen debe pesar menos de 2 MB.", true);
        return;
    }

    try {
        avisar("Subiendo foto…");
        const datos = new FormData();
        datos.append("archivo", archivo);
        const res = await fetch("/api/admin/imagenes", { method: "POST", body: datos, credentials: "same-origin" });
        const cuerpo = await res.json().catch(() => null);
        if (!res.ok) throw new Error((cuerpo && cuerpo.message) || "No se pudo subir la foto.");
        fotoRuta = cuerpo.path;
        fotoVista.src = urlFoto(fotoRuta);
        avisar("Foto lista. Pulsa «Guardar Cambios» para conservarla.");
    } catch (error) {
        avisar(error.message, true);
    } finally {
        fotoArchivo.value = "";
    }
});

// Mantiene al día el nombre/correo que el panel guarda de la sesión
function actualizarSesion(usuario) {
    [sessionStorage, localStorage].forEach(almacen => {
        try {
            const actual = JSON.parse(almacen.getItem("sammy_user"));
            if (actual) almacen.setItem("sammy_user", JSON.stringify({ ...actual, ...usuario }));
        } catch (error) { /* almacenamiento bloqueado: no es grave */ }
    });
    const nombre = document.querySelector(".sidebar-profile h3");
    if (nombre && usuario.name) nombre.textContent = usuario.name;
}

// Guardar cambios (perfil -> tabla usuario; preferencias/empresa -> tabla configuracion)
formulario.addEventListener("submit", async function (e) {
    e.preventDefault();

    const boton = document.getElementById("guardar");
    if (boton) boton.disabled = true;

    try {
        const r = await API.http("PUT", "/admin/configuracion", obtenerDatos());
        guardados = r;
        mostrarDatos(r);
        actualizarSesion(r.usuario || {});
        marcarCampos(null);
        // El menú lateral de esta y de las demás páginas toma el nombre y la foto guardados
        if (window.SammyPerfil) window.SammyPerfil.pintar({ nombre: r.nombre, foto: r.foto || "" });

        document.getElementById("actual").value = "";
        document.getElementById("nueva").value = "";
        avisar(r.claveCambiada
            ? "Configuración guardada. Tu contraseña fue actualizada."
            : "Configuración guardada correctamente.");
    } catch (error) {
        const detalle = error.fields ? Object.values(error.fields).join(" ") : "";
        marcarCampos(error.fields);
        avisar(detalle || error.message || "No se pudo guardar. Revisa tu conexión e inténtalo de nuevo.", true);
    } finally {
        if (boton) boton.disabled = false;
    }
});

// Cancelar cambios: vuelve a lo último que está guardado en MySQL
document.getElementById("cancelar").addEventListener("click", function () {
    if (guardados) {
        mostrarDatos(guardados);
    } else {
        formulario.reset();
        fotoRuta = "";
        fotoVista.src = fotoPredeterminada;
    }

    document.getElementById("actual").value = "";
    document.getElementById("nueva").value = "";
    fotoArchivo.value = "";

    marcarCampos(null);
    avisar("Cambios cancelados.");
});

// Menú en celulares
const abrirMenu = document.getElementById("abrirMenu");
const sidebar = document.getElementById("sidebar");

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

// Inicializar
cargarConfiguracion();