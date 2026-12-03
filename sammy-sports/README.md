# Sammy Sports — proyecto Spring Boot (Spring Tools)

Tienda + panel de administración. Spring Boot 4.1.2 · Java 25 · MySQL 8.0.16+ · Thymeleaf.
Construido según `docs/GUIA_SPRING_BOOT.docx`.

## Qué trae
- 32 entidades JPA (una por tabla), 4 de solo lectura (vistas), 10 enums y 36 repositorios.
- `PaginaController`: sirve las 35 páginas HTML con las mismas rutas de siempre.
- `GET /api/diagnostico`: cuenta filas de las tablas/vistas para comprobar la conexión.
- `src/main/resources/templates` (HTML) y `static` (css, js, img).
- `database/`: scripts SQL.  `docs/`: guía y contrato de API.

## Puesta en marcha
1. **Base de datos** (MySQL Workbench): ejecuta `database/00_crear_base.sql` y luego
   `database/V1__schema.sql` con la base `sammy_sports` seleccionada.
   Debe dar 32 tablas y 4 vistas (consulta del Paso 0 de la guía).
2. **Importar**: Spring Tools → File > Import > Maven > *Existing Maven Projects* → carpeta `sammy-sports`.
   Espera a que Maven descargue las dependencias.
3. **Clave de MySQL**: en `src/main/resources/application.properties` cambia `TU_CLAVE`
   o define la variable de entorno `DB_PASSWORD` (Run Configurations > Environment).
4. **Ejecutar**: clic derecho en el proyecto → Run As > Spring Boot App.
5. **Verificar**: `http://localhost:8080/api/diagnostico` (JSON con conteos) y `http://localhost:8080/`.

## Datos de ejemplo (opcional)
`database/opcional/V2__admin_inicial.sql` y luego `V3__datos_demo.sql` y `V4__catalogo.sql` (en ese orden):
16 productos, 3 pedidos con abonos, insumos con stock, gastos y 2 cotizaciones.
El admin de V2 queda con contraseña bloqueada hasta que exista el login del backend.

## Conectar el frontend con MySQL (ya viene activado)
`static/js/config.js` trae `USE_MOCK: false`, `USE_COOKIES: true` y `API_BASE_URL: '/api'`.

1. **Contrasena del admin**: define la variable de entorno `SAMMY_ADMIN_PASSWORD` (minimo 8 caracteres)
   en Run Configurations > Environment, o escribela en `sammy.admin.password` de `application.properties`
   (sin subirla a Git). Al arrancar se crea o desbloquea `admin@sammysports.com`.
2. Ejecuta la app y entra a `http://localhost:8080/inicioSesion.html` con ese correo y esa contrasena.
3. `Pedidos` ya lee y escribe en MySQL (crear, editar estado, planilla, eliminar = anular).
4. Cotiza desde la tienda (`/catalogo.html` > carrito > Solicitar): queda en la tabla `cotizacion`;
   el admin la ve en `GET /api/cotizaciones` (logueado).

## Seguridad aplicada en el servidor
- Contrasenas con BCrypt. Sesion en cookie httpOnly. `/admin/*.html` y `/api/pedidos/**` exigen rol ADMIN.
- Limites de intentos: login, codigos de recuperacion y cotizaciones.
- `/api/diagnostico` ahora exige sesion de admin.
- `sammy.auth.dev-codes=true` devuelve el codigo de recuperacion en la respuesta: **solo desarrollo**.

## Estado actual
- Conectado a MySQL: login/registro/recuperacion, cotizaciones y Pedidos (con pagos).
- Conectado tambien: Inventario, Insumos (con categorias propias), Consumo, Personal, Nomina (vista previa),
  Catalogo admin, Configuracion y Reportes.
- Siguen con datos locales del navegador: Cierre de caja y Panel de control.
- Las paginas `cambiocontrasena.html` y `Recuperarcontrasena.html` ya no llevan «n con tilde» (Paso 9.2).
- No incluye `mvnw`: Spring Tools usa su Maven integrado.


## Catálogo desde la base de datos

- La tienda (`catalogo.html`, `producto.html?p=<slug>`) lee `GET /api/products`. Ya no hay 16 páginas fijas.
- El panel **Catálogo** crea/edita/oculta/borra productos y sube fotos. Requiere ejecutar `V4__catalogo.sql`
  (descripciones e imágenes de los 16 productos iniciales).
- Las fotos subidas se guardan en la carpeta `uploads/` (propiedad `sammy.uploads.dir`), **fuera de MySQL**:
  respáldala junto con la base de datos y no la borres al desplegar. En MySQL solo queda la ruta.

## Reportes, insumos y configuración desde la base de datos

- **Inventario, Registro de insumos y Consumo de materiales** guardan en MySQL (`materiales`, `movimientomaterial`).
  El stock no se guarda: es la suma de los movimientos, así que siempre cuadra con el consumo.
- **Reportes** se calcula en cada visita con lo guardado: pagos (ingresos), gastos operativos, nómina e insumos
  consumidos. Desde la propia pantalla se puede **registrar un gasto operativo** y descargar los CSV de detalle.
- **Configuración** guarda el perfil del admin en `usuario` (incluye cambio de contraseña) y el resto en `configuracion`.
- Sigue en `localStorage` (todavía sin API): Cierre de caja, Nómina, Personal y Panel de control. Por eso los gastos
  que se anoten en Cierre de caja **no aparecen aún en Reportes**.

## Personal, categorías de insumo y exportaciones

- **Personal**: se agregan trabajadores (código `SS-###` automático), se registra su producción en unidades y los
  adelantos; todo queda en `empleados`, `detalleproduccion` y `adelantonomina`. Los que se dan de baja pasan a
  `INACTIVO` (no se borran). **Nómina** muestra el comprobante de lo pendiente de pago de cada trabajador.
- **Registro de insumos**: la lista de categorías sale de la base y se puede crear otra con «+ Agregar otra categoría».
- **Exportar**: cada botón genera su CSV o PDF desde `exportar.js` (sin dependencias). Los PDF se descargan con
  nombre y fecha, por ejemplo `inventario_sammy_sports_2026-12-03.pdf`.
- Pendiente: «cerrar ciclo / registrar pago» de nómina. Mientras no exista, la producción de los trabajadores no
  suma a la nómina de Reportes.
