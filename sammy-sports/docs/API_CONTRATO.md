# Contrato de la API (lo que el frontend espera)

Base: `API_BASE_URL` en `js/config.js` (ej. `https://api.sammysports.com/api`).
Formato: JSON (`Content-Type: application/json`), UTF-8.

## Errores (todas las rutas)

Códigos HTTP normales (400, 401, 403, 404, 409, 422, 429, 5xx). Cuerpo recomendado:

```json
{ "message": "Texto legible para el usuario", "code": "INVALID_CODE", "errors": { "email": "Correo ya registrado." } }
```

- `message` se muestra tal cual al usuario.
- `errors` (opcional) marca campos concretos. Claves: `email`, `password`, `name`, `phone`,
  y en cotizaciones `customer.name`, `customer.phone`, `customer.email`, `notes`.
- Un **401 con sesión activa** cierra la sesión y manda al login (token vencido).

## Autenticación

| Método y ruta | Cuerpo | Respuesta 200 |
|---|---|---|
| `POST /auth/login` | `{ email, password }` | `{ token, user: { id, name, email, phone, role } }` (`role`: `admin` \| `customer`) |
| `POST /auth/register` | `{ name, email, phone, password }` (phone en `+573001234567`, password ≥ 8) | `{ user }` · 409 si el correo existe |
| `GET /auth/me` | — (Bearer) | `{ user }` |
| `POST /auth/logout` | — | `{}` |
| `POST /auth/forgot-password` | `{ email }` | `{ message }` — **misma respuesta exista o no el correo** |
| `POST /auth/verify-code` | `{ email, code }` (6 dígitos) | `{ resetToken }` · 400 `INVALID_CODE` |
| `POST /auth/reset-password` | `{ email, resetToken, password }` | `{ message }` · 400 `INVALID_RESET` |

Autorización: `Authorization: Bearer <token>`. Si `USE_COOKIES: true`, el backend emite una
cookie `httpOnly; Secure; SameSite` y el front no guarda token (CORS con `credentials`).

Recomendado en el backend: límite de intentos en login y verify-code (429), códigos que vencen
(10 min) y se usan una sola vez, contraseñas con hash (bcrypt/argon2), HTTPS obligatorio.

## Cotizaciones

`POST /quotes` (público, no requiere token)

```json
{
  "customer": { "name": "Ana García", "phone": "+573001234567", "email": null },
  "items": [ { "productId": "uniforme-america", "name": "Uniforme America", "size": "L", "quantity": 3 } ],
  "notes": "Colores del equipo...",
  "source": "web-cotizacion"
}
```

Solicitud general desde el inicio (`source: "web-home"`): `items: []` y

```json
"request": { "category": "futbol", "estimatedQuantity": 40 }
```

Respuesta 201/200: `{ "id": "COT-000123", "status": "received", "createdAt": "2026-11-24T12:00:00Z" }`

- `size`: `S`, `M`, `L`, `XL` · `quantity`: 1 a 99.
- **El servidor debe recalcular precios** a partir de `productId`; el frontend no envía precios.
- `productId` = identificador del producto (hoy el *slug* del nombre del catálogo; ver tabla en LEEME.md).

## Pedidos (panel admin) — requieren token de rol `admin`

| Método y ruta | Cuerpo | Respuesta |
|---|---|---|
| `GET /pedidos` | — | `{ "items": [pedido, ...] }` (o directamente el arreglo) |
| `GET /pedidos/:id` | — | `{ "pedido": {...} }` o el objeto · 404 si no existe |
| `POST /pedidos` | datos del pedido | pedido creado (**el servidor genera el `id`**, p. ej. `ORD-8901`) |
| `PATCH /pedidos/:id` | campos a cambiar | pedido actualizado · 404 si no existe |
| `DELETE /pedidos/:id` | — | 204/200 · 404 si no existe |

Pedido: `{ id, cliente, uniforme, notas, cantidadIntegrantes, confeccionista, fechaLimite (yyyy-mm-dd),
estado (activo|confeccion|listo|entregado), total, abonado }`. `saldo` y `estadoPago` se derivan de
`total` y `abonado`; no hace falta guardarlos. Las demás pantallas del admin (inventario, nómina,
cierre de caja, catálogo, personal, configuración, consumo de materiales) todavía guardan en localStorage.

## Catálogo (implementado)

El catálogo de la tienda sale de MySQL (`productos`, `productoimagen`, `categorias`). El panel
(Catálogo) escribe en las mismas tablas, así que lo que el admin guarda es lo que ve el cliente.

---

## Implementado en el backend (Spring Boot) — extensiones al contrato

**Sesion:** el backend emite la cookie `JSESSIONID` (httpOnly, SameSite=Lax). Por eso `login`
devuelve `{ "token": null, "user": {...} }` y el frontend usa `USE_COOKIES: true`.

| Metodo y ruta | Quien | Notas |
|---|---|---|
| `POST /api/auth/register` `login` `logout` | publico | Limite de intentos en login (5 / 15 min por correo+IP) |
| `GET /api/auth/me` | con sesion | 401 si la sesion vencio |
| `POST /api/auth/forgot-password` `verify-code` `reset-password` | publico | `devCode` solo si `sammy.auth.dev-codes=true` |
| `POST /api/quotes` | publico | 10 por hora y por IP. El precio lo pone el servidor |
| `GET /api/cotizaciones` | admin | Listado de solo lectura |
| `GET /api/pedidos` · `GET/PATCH/DELETE /api/pedidos/:id` · `POST /api/pedidos` | admin | `:id` = codigo (`ORD-0004`) |
| `GET /api/pedidos/:id/pagos` · `POST /api/pedidos/:id/pagos` | admin | Body: `{ monto, metodoPago, referencia }` |
| `POST /api/pedidos/:id/pagos/:pagoId/anular` | admin | Body: `{ motivo }` |
| `GET /api/metodos-pago` | admin | Efectivo, Nequi, Daviplata, Bancolombia |

**Reglas de negocio**
- `abonado` es la suma de los pagos vigentes. En `POST`/`PATCH /pedidos`, un `abonado` MAYOR al actual
  crea un pago por la diferencia (medio: `metodoPago` del body, o *Efectivo*). Un `abonado` menor
  responde 422: hay que anular el pago equivocado.
- `DELETE /pedidos/:id` **anula** el pedido (no lo borra) y responde 409 si tiene pagos vigentes.
- `cliente` y `confeccionista` llegan como texto: el cliente se busca por nombre (o se crea); el
  confeccionista se busca por nombre/codigo (o se crea un empleado minimo, porque Personal aun usa localStorage).
- `jugadores` (planilla) se reemplaza completo cuando viene en el body: `{ nombre, numero, camiseta,
  pantalon, posicion: "Jugador de Campo"|"Arquero", observaciones }`.
- Errores: `{ message, code, errors? }`. 401 sin sesion, 403 sin rol admin, 422 validacion, 409 conflicto, 429 limite.

### Catálogo

| Endpoint | Quién | Descripción |
|---|---|---|
| `GET /api/products` | público | Productos visibles (`active=true`) agrupables por `category.slug`. |
| `GET /api/products/{slug}` | público | Detalle. 404 si no existe **o está oculto**. |
| `GET /api/categories` | público | `{items:[{slug,name}]}` |
| `GET /api/admin/productos` | admin | Todos, incluidos ocultos. |
| `POST /api/admin/productos` | admin | Crea. Cuerpo: `{nombre, categoria(slug), precio, descripcion, disponible, activo, imagenes:[ruta,...]}`. El servidor genera `slug` y `code`. |
| `PATCH /api/admin/productos/{slug}` | admin | Edición parcial (también sirve para ocultar: `{activo:false}`). |
| `DELETE /api/admin/productos/{slug}` | admin | Borra; **409 `IN_USE`** si ya aparece en cotizaciones/pedidos (entonces se oculta). |
| `POST /api/admin/imagenes` | admin | `multipart/form-data`, campo `archivo` (JPG/PNG/WEBP/AVIF, máx. 5 MB, validado por contenido). Devuelve `{path:"uploads/catalogo/xxx.png"}`. |

Producto: `{ id(=slug, es el productId del carrito y de POST /quotes), code, name, description,
price, category:{slug,name}, available, active, image, images[] }`. La primera imagen es la principal.
Las rutas de imagen son relativas a la raíz del sitio (`img/...` del proyecto o `uploads/...` subidas).
`POST /api/quotes` solo acepta productos visibles: un producto oculto no se puede cotizar.

### Insumos, consumos, gastos, reportes y configuración (solo admin)

| Endpoint | Descripción |
|---|---|
| `GET /api/admin/insumos` | Materiales activos con `stock` (= suma de movimientos), `estado` Crítico/Adecuado. |
| `POST /api/admin/insumos` | `{sku?, nombre, categoria, proveedor?, stock, unidad, costo, alertaMinima?}`. Crea el material y su movimiento INICIAL. `sku` se genera si va vacío; 409 `SKU_EXISTS` si se repite. |
| `GET /api/admin/insumos/categorias` | `{items:[nombres]}`: las 4 predefinidas (Tela, Hilo, Herrajes, Estampación) + las creadas, sin repetir. |
| `POST /api/admin/insumos/categorias` | `{nombre}` (máx. 100). Si ya existe (sin importar mayúsculas) devuelve la existente. |
| `DELETE /api/admin/insumos/{sku}` | Lo oculta (no se borra: el historial de consumo y los reportes se conservan). |
| `GET /api/admin/consumos?fecha=` o `?desde=&hasta=` | Consumos (movimientos tipo CONSUMO). Sin parámetros = hoy. |
| `POST /api/admin/consumos` | `{sku, cantidad, fecha, pedidoId?, nota?}`. Valida stock (fila bloqueada), guarda el costo unitario del momento. |
| `DELETE /api/admin/consumos/{id}` | Corrige un error de captura; el stock se recalcula solo. |
| `GET /api/admin/gastos?desde=&hasta=` · `GET /api/admin/gastos/categorias` | Gastos operativos y sus categorías. |
| `POST /api/admin/gastos` · `DELETE /api/admin/gastos/{id}` | `{concepto, categoria, monto, fecha}`. |
| `GET /api/admin/reportes/resumen?meses=3\|6\|12` | `{desde, hasta, totales, meses[], ultimosGastos[], insumos[]}` calculado al vuelo. |
| `GET /api/admin/configuracion` · `PUT /api/admin/configuracion` | Perfil del admin (tabla `usuario`) + preferencias/empresa/foto/2FA (tabla `configuracion`). Para cambiar la contraseña se envían `actual` y `nueva` (mín. 8). |

Reglas de los reportes: **Ingresos** = pagos no anulados; **Gastos** = gastos operativos + nómina devengada +
insumos consumidos (al costo guardado en el consumo); **Ganancias** = Ingresos − Gastos. Las compras de material se
informan aparte y no se suman (evita contar dos veces un insumo comprado y luego consumido).

### Personal y nómina (solo admin)

| Endpoint | Descripción |
|---|---|
| `GET /api/admin/personal` | `{items:[{id, nombre, documento, telefono, operacion, tarifa, unidades, bruto, adelantos}], totalAdelantos, cantidadAdelantos}`. `unidades`/`bruto` = producción aún sin pagar; `adelantos` = aprobados sin descontar. |
| `POST /api/admin/personal` | `{nombre, apellido, operacion, tarifa, documento?, telefono?}`. El código `SS-###` se genera solo. 422 si falta algo o el documento ya existe. |
| `DELETE /api/admin/personal/{codigo}` | Baja lógica (`INACTIVO`): conserva producción, pedidos y comprobantes. |
| `POST /api/admin/personal/{codigo}/produccion` | `{cantidad, operacion?, fecha?}`. Guarda `detalleproduccion` con la tarifa vigente. |
| `POST /api/admin/personal/{codigo}/adelantos` | `{monto}`. Guarda `adelantonomina` como APROBADO. |
| `GET /api/admin/personal/{codigo}/comprobante` | Lo pendiente de pago: `{productos[], deducciones[], totalIngresos, totalDeducciones, neto}`. |
| `GET /api/admin/personal/comprobantes` | Lo mismo de todos los activos con algo pendiente (PDF por lote). |

El comprobante es una **vista previa** de lo pendiente: todavía no cierra el ciclo (no crea `comprobantepago`), por eso
la nómina de Reportes —que lee `comprobantepago`— no refleja esta producción hasta implementar el cierre de pago.

### Exportaciones (frontend)

`static/admin/js/exportar.js` (`window.SammyExport`) genera CSV (BOM UTF-8, comillas, protección contra fórmulas de
Excel) y PDF reales sin librerías externas. Cada botón exporta los datos de su sección: Inventario (PDF, respeta
búsqueda y filtro), Consumo, Pedidos, Catálogo y Personal (CSV), Personal (PDF por lote), Nómina (PDF individual),
Detalle de pedido (PDF de la planilla) y Reportes (CSV, PDF y detalles).
