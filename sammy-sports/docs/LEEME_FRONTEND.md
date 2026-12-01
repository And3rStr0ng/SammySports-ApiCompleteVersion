# Sammy Sports — frontend corregido y listo para API

## Cómo conectarlo a tu API
1. Abre `js/config.js`.
2. Pon `API_BASE_URL` con la URL de tu backend y `USE_MOCK: false`.
3. Implementa los endpoints de `docs/API_CONTRATO.md` (CORS habilitado para el dominio del sitio).

Con `USE_MOCK: true` (valor actual) todo funciona sin servidor, guardando en localStorage.
Usuario demo: `admin@sammysports.com` / `Admin12345`. En la recuperación de contraseña el código
aparece en un aviso en pantalla (no hay correo real). **El modo demo no es seguro: solo desarrollo.**

## Flujos incluidos
- Inicio de sesión (con "mantener sesión"), redirección por rol (admin → `{RUTAS.ADMIN}`) y `?next=`.
- Crear cuenta → inicio de sesión.
- Recuperar contraseña: pedir código (con espera de 60 s para reenviar) → verificar código → nueva contraseña.
- Barra de navegación con estado de sesión (Iniciar sesión / nombre + Salir / botón Admin solo para admin).
- Catálogo → detalle → cotización con carrito (talla, cantidad, contador en la barra) → `POST /quotes`.
- Formulario de inicio ("Solicita tu cotización") → `POST /quotes`.
- `js/guard.js` para proteger páginas del panel admin (ver comentario dentro del archivo).

## Archivos JS
| Archivo | Para qué sirve |
|---|---|
| `config.js` | URL de la API, modo demo, WhatsApp, rutas |
| `api.js` | Cliente HTTP, sesión, errores, simulador (modo demo) |
| `ui.js` | Alertas, avisos, botón en carga, errores por campo |
| `cart.js` | Carrito de cotización (localStorage) |
| `common.js` | Barra (sesión, carrito), mostrar contraseña, coincidencia |
| `auth.js` | Login, registro, recuperación |
| `catalogo.js`, `detalle.js`, `cotizacion.js`, `home.js` | Lógica de cada página |
| `guard.js` | Protección de páginas con sesión/rol |

## Panel admin (carpeta `admin/`)
- Todas las páginas exigen sesión con rol `admin` (`js/guard.js` en el `<head>`); si no, van al login y vuelven.
- "Cerrar Sesión" ahora cierra la sesión de verdad (antes solo enlazaba a `../index.html`; en Nómina ni eso).
- El perfil del menú muestra el nombre del usuario conectado.
- Pedidos (`Pedidos.html`, `detallePedido.html`, `ConsumoMateriales.html`) usan `/pedidos` de la API cuando
  `USE_MOCK: false`; con `true` siguen con los datos de ejemplo en localStorage.
- Corregido: `cierreCaja.html` enlazaba `consumoMateriales.html` (la página es `ConsumoMateriales.html`; falla en Linux).
- **Sigue en localStorage** (hay que migrarlo cuando tengas los endpoints): inventario, nómina/adelantos, cierre de caja,
  catálogo admin, configuración, consumo de materiales, personal, reportes.
- El menú lateral no enlaza Nómina, Cierre de caja ni Consumo de materiales (solo se llega desde otras pantallas).

## Errores corregidos
1. **Contraseñas en la URL**: los formularios de acceso usaban `method="get"`; ahora `post` + JS.
2. **`cotizacion.html` cargaba `cotizacion.js` dos veces** (listeners duplicados).
3. **`catalogo.js` traía pegado todo `sammy.js`** (código duplicado); `sammy.js` se reemplazó por módulos.
4. **Productos duplicados en la cotización**: el id salía del texto del título y no coincidía entre
   catálogo y detalle (voleibol y escolares). Ahora cada producto tiene `data-product-id`.
5. **Talla siempre "M"** desde el detalle: se agregó selector de talla.
6. **Formularios sin conexión**: login, registro, recuperación, cambio de contraseña y solicitud del
   inicio no hacían nada (recargaban la página).
7. **`cambiocontraseña.html`** mostraba un correo fijo (`admin@sammysports.com`) y no exigía 8 caracteres.
8. **Tarjeta "¿Tienes una idea distinta?"** mostraba el precio `$??.??? COP`; se quitó.
9. **Textos alternativos (alt) incorrectos**: casi todo el catálogo decía "Pantaloneta Essential" y las
   páginas de detalle "Pro Elite Performance Jersey"; ahora usan el nombre del producto.
10. **Migas de pan** con guiones bajos (`Uniforme_America`) y typo **"Diaro"** → "Diario".
11. **Enlace roto** `admin/panelControl.html` en el inicio: ahora el botón Admin solo se muestra a admin
    (la carpeta `admin/` no venía en el RAR; cópiala aparte).
12. **Barra de navegación**: el botón del carrito ya tiene contador.
13. Se quitó del zip una captura de pantalla suelta (`img/Captura de pantalla ... .png`) que ningún archivo usaba.

## Cosas que NO cambié (decídelo tú)
- **Precio del "Tercer Uniforme Junior"**: catálogo $85.000 vs detalle $50.000.
- **Nombres distintos** entre catálogo y detalle (p. ej. "Uniforme Seleccion Brasileña" vs "Uniforme Seleccion Brasil Voleibol").
- **Nombres de archivos/carpetas inconsistentes**: `detallesUniformesFutbol` vs `detallesuniformesbaloncesto`,
  `UniformeAmerica.html` vs `uniformeMadrid.html`, `img/voliebol`, `Unifome-futbol.jpg`, `unifrome-escolar.jpg`,
  y archivos con ñ. En servidores Linux las mayúsculas importan. No los renombré porque tu panel admin
  podría enlazarlos.
- La nota "Solo personal autorizado" aparece también en *Crear cuenta*, que es público.

## IDs de producto (deben existir igual en la base de datos)
| productId | Nombre en catálogo | Categoría |
|---|---|---|
| `tercer-uniforme-junior` | Tercer Uniforme Junior | futbol |
| `uniforme-america` | Uniforme America | futbol |
| `uniforme-atletico-de-madrid` | Uniforme Atletico de Madrid | futbol |
| `uniforme-barcelona` | Uniforme Barcelona | futbol |
| `uniforme-real-madrid` | Uniforme Real Madrid | futbol |
| `uniforme-los-angeles-lakers` | Uniforme Los Angeles Lakers | baloncesto |
| `uniforme-chicago-bulls` | Uniforme Chicago Bulls | baloncesto |
| `uniforme-boston-celtics` | Uniforme Boston Celtics | baloncesto |
| `uniforme-golden-state-warriors` | Uniforme Golden State Warriors | baloncesto |
| `uniforme-new-york-knicks` | Uniforme New York Knicks | baloncesto |
| `uniforme-seleccion-colombia` | Uniforme Seleccion Colombia | voleibol |
| `uniforme-seleccion-japonesa` | Uniforme Seleccion Japonesa | voleibol |
| `uniforme-seleccion-brasilena` | Uniforme Seleccion Brasileña | voleibol |
| `uniforme-escolar-colegio1` | Uniforme Escolar Colegio1 | escolares |
| `uniforme-escolar-colegio2` | Uniforme Escolar Colegio2 | escolares |
| `uniforme-escolar-colegio3` | Uniforme Escolar Colegio3 | escolares |
