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
        mensaje.textContent = "No se pudo cargar la configuración: " + error.message;
    }
}

// Subir la foto en cuanto se elige (se asocia al perfil al pulsar "Guardar Cambios")
fotoArchivo.addEventListener("change", async function () {
    const archivo = fotoArchivo.files[0];

    if (!archivo) return;

    if (!archivo.type.startsWith("image/")) {
        mensaje.textContent = "Selecciona un archivo de imagen.";
        return;
    }

    if (archivo.size > 2 * 1024 * 1024) {
        mensaje.textContent = "La imagen debe pesar menos de 2 MB.";
        return;
    }

    try {
        mensaje.textContent = "Subiendo foto…";
        const datos = new FormData();
        datos.append("archivo", archivo);
        const res = await fetch("/api/admin/imagenes", { method: "POST", body: datos, credentials: "same-origin" });
        const cuerpo = await res.json().catch(() => null);
        if (!res.ok) throw new Error((cuerpo && cuerpo.message) || "No se pudo subir la foto.");
        fotoRuta = cuerpo.path;
        fotoVista.src = urlFoto(fotoRuta);
        mensaje.textContent = "Foto lista. Pulsa «Guardar Cambios» para conservarla.";
    } catch (error) {
        mensaje.textContent = error.message;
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

        document.getElementById("actual").value = "";
        document.getElementById("nueva").value = "";
        mensaje.textContent = r.claveCambiada
            ? "Configuración guardada. Tu contraseña fue actualizada."
            : "Configuración guardada correctamente.";
    } catch (error) {
        const detalle = error.fields ? Object.values(error.fields).join(" ") : "";
        mensaje.textContent = detalle || error.message;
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

    mensaje.textContent = "Cambios cancelados.";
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