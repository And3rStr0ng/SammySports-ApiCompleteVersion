-- =====================================================================
-- Sammy Sports — V1__schema.sql
-- MySQL 8.0.16+ (necesita CHECK y columnas generadas) · InnoDB · utf8mb4
-- Flyway: src/main/resources/db/migration/V1__schema.sql
--
-- Cambios clave frente al borrador:
--  * Saldo, abonado y estado de pago ya no se guardan: salen de la vista
--    v_pedido_saldo (Total - pagos no anulados).
--  * "detallepedido" estaba mezclando dos cosas: lineas comerciales
--    (detallepedido) y la planilla de jugadores (integrantepedido).
--  * "inventario" era la receta de cada producto -> recetaproducto.
--    El stock real sale de movimientomaterial (vista v_stock_material).
--  * reportegeneral se elimino: es derivable (vista v_resumen_mensual).
--  * Nuevas: cotizacion, detallecotizacion, productoimagen, talla,
--    integrantepedido, deduccionnomina, cierrecajadetalle,
--    movimientomaterial, categoriagasto, configuracion, recuperacionclave.
--  * Nada financiero se borra: pedidos se ANULAN, pagos se ANULAN.
--  * Revision 2 (alineada con docs/API_CONTRATO.md): productos.Slug (= productId),
--    campos extra en cotizacion, reset de contraseña en 2 pasos, stock minimo
--    opcional (como en Inventario) y consumo de materiales con costo.
-- =====================================================================

SET NAMES utf8mb4;

-- ---------------------------------------------------------------------
-- 1. Seguridad y clientes
-- ---------------------------------------------------------------------
CREATE TABLE usuario (
  idUsuario      INT UNSIGNED NOT NULL AUTO_INCREMENT,
  NombreCompleto VARCHAR(150) NOT NULL,
  Correo         VARCHAR(100) NOT NULL,
  Telefono       VARCHAR(20)  NULL,
  PasswordHash   VARCHAR(255) NOT NULL,            -- BCrypt, nunca texto plano
  Rol            ENUM('ADMIN','CLIENTE') NOT NULL DEFAULT 'CLIENTE',
  Estado         ENUM('ACTIVO','INACTIVO') NOT NULL DEFAULT 'ACTIVO',
  CreadoEn       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  ActualizadoEn  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (idUsuario),
  UNIQUE KEY uq_usuario_correo (Correo)
) ENGINE=InnoDB;

-- Flujo "Recuperar contraseña" (codigo de 6 digitos de la pantalla)
CREATE TABLE recuperacionclave (
  idRecuperacion INT UNSIGNED NOT NULL AUTO_INCREMENT,
  idUsuario      INT UNSIGNED NOT NULL,
  CodigoHash     VARCHAR(255) NOT NULL,            -- guardar hash, no el codigo
  ExpiraEn       DATETIME NOT NULL,
  UsadoEn        DATETIME NULL,
  Intentos       TINYINT UNSIGNED NOT NULL DEFAULT 0,
  ResetTokenHash VARCHAR(255) NULL,                -- se llena tras POST /auth/verify-code
  ResetExpiraEn  DATETIME NULL,
  CreadoEn       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (idRecuperacion),
  KEY idx_recup_usuario (idUsuario, ExpiraEn),
  CONSTRAINT fk_recup_usuario FOREIGN KEY (idUsuario) REFERENCES usuario (idUsuario) ON DELETE CASCADE
) ENGINE=InnoDB;

-- Un cliente puede existir SIN cuenta (el admin lo crea desde WhatsApp).
CREATE TABLE clientes (
  idCliente  INT UNSIGNED NOT NULL AUTO_INCREMENT,
  idUsuario  INT UNSIGNED NULL,
  Documento  VARCHAR(30)  NULL,
  Nombre     VARCHAR(150) NOT NULL,
  Telefono   VARCHAR(20)  NULL,                    -- formato E.164: +573001234567
  Correo     VARCHAR(100) NULL,
  Direccion  VARCHAR(255) NULL,
  CreadoEn   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (idCliente),
  UNIQUE KEY uq_cliente_usuario (idUsuario),
  UNIQUE KEY uq_cliente_documento (Documento),
  KEY idx_cliente_telefono (Telefono),
  CONSTRAINT fk_cliente_usuario FOREIGN KEY (idUsuario) REFERENCES usuario (idUsuario) ON DELETE SET NULL
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 2. Personal (se necesita antes que pedido por idConfeccionista)
-- ---------------------------------------------------------------------
CREATE TABLE empleados (
  idEmpleado     INT UNSIGNED NOT NULL AUTO_INCREMENT,
  Codigo         VARCHAR(20)  NOT NULL,            -- p. ej. SS-042
  Documento      VARCHAR(30)  NULL,
  Nombre         VARCHAR(80)  NOT NULL,
  Apellido       VARCHAR(80)  NOT NULL,
  Telefono       VARCHAR(20)  NULL,
  Operacion      VARCHAR(60)  NOT NULL,            -- Corte, Costura, Ensamblaje...
  TarifaUnitaria DECIMAL(12,2) NOT NULL DEFAULT 0,
  Estado         ENUM('ACTIVO','INACTIVO') NOT NULL DEFAULT 'ACTIVO',
  PRIMARY KEY (idEmpleado),
  UNIQUE KEY uq_empleado_codigo (Codigo),
  UNIQUE KEY uq_empleado_documento (Documento),
  CONSTRAINT ck_empleado_tarifa CHECK (TarifaUnitaria >= 0)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 3. Catalogo
-- ---------------------------------------------------------------------
CREATE TABLE categorias (
  idCategoria     INT UNSIGNED NOT NULL AUTO_INCREMENT,
  NombreCategoria VARCHAR(100) NOT NULL,
  Slug            VARCHAR(50)  NOT NULL,           -- el data-categoria de catalogo.html
  Activa          TINYINT(1)   NOT NULL DEFAULT 1,
  PRIMARY KEY (idCategoria),
  UNIQUE KEY uq_categoria_nombre (NombreCategoria),
  UNIQUE KEY uq_categoria_slug (Slug)
) ENGINE=InnoDB;

CREATE TABLE productos (
  idProducto     INT UNSIGNED NOT NULL AUTO_INCREMENT,
  Codigo         VARCHAR(45)  NOT NULL,
  Slug           VARCHAR(80)  NOT NULL,            -- = productId del frontend (uniforme-america)
  NombreProducto VARCHAR(150) NOT NULL,
  Descripcion    TEXT NULL,
  PrecioUnitario DECIMAL(12,2) NOT NULL,
  idCategoria    INT UNSIGNED NOT NULL,
  Disponible     TINYINT(1) NOT NULL DEFAULT 1,    -- "En Stock" / "Sin Stock"
  Activo         TINYINT(1) NOT NULL DEFAULT 1,    -- 0 = oculto (no se borra)
  CreadoEn       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  ActualizadoEn  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (idProducto),
  UNIQUE KEY uq_producto_codigo (Codigo),
  UNIQUE KEY uq_producto_slug (Slug),
  KEY idx_producto_categoria (idCategoria, Activo),
  CONSTRAINT ck_producto_precio CHECK (PrecioUnitario >= 0),
  CONSTRAINT fk_producto_categoria FOREIGN KEY (idCategoria) REFERENCES categorias (idCategoria)
) ENGINE=InnoDB;

CREATE TABLE productoimagen (
  idProductoImagen INT UNSIGNED NOT NULL AUTO_INCREMENT,
  idProducto       INT UNSIGNED NOT NULL,
  Ruta             VARCHAR(255) NOT NULL,          -- p. ej. img/futbol/America/america1.png
  Orden            TINYINT UNSIGNED NOT NULL DEFAULT 1,
  EsPrincipal      TINYINT(1) NOT NULL DEFAULT 0,
  PRIMARY KEY (idProductoImagen),
  UNIQUE KEY uq_imagen_orden (idProducto, Orden),
  CONSTRAINT fk_imagen_producto FOREIGN KEY (idProducto) REFERENCES productos (idProducto) ON DELETE CASCADE
) ENGINE=InnoDB;

-- Etiquetas de talla validas (las del formulario: S, M, L, XL)
CREATE TABLE talla (
  Etiqueta VARCHAR(10) NOT NULL,
  Orden    TINYINT UNSIGNED NOT NULL,
  PRIMARY KEY (Etiqueta)
) ENGINE=InnoDB;

-- Guia de medidas que se muestra en la pagina del producto
CREATE TABLE tallaje (
  idTallaje         INT UNSIGNED NOT NULL AUTO_INCREMENT,
  Etiqueta          VARCHAR(10) NOT NULL,
  Genero            ENUM('HOMBRE','MUJER','NINO') NOT NULL,
  Pecho_cm          DECIMAL(5,1) NULL,
  Altura_cm         DECIMAL(5,1) NULL,
  Cintura_cm        DECIMAL(5,1) NULL,
  Cadera_cm         DECIMAL(5,1) NULL,
  TiroEntrePierna_cm DECIMAL(5,1) NULL,
  PRIMARY KEY (idTallaje),
  UNIQUE KEY uq_tallaje (Etiqueta, Genero),
  CONSTRAINT fk_tallaje_talla FOREIGN KEY (Etiqueta) REFERENCES talla (Etiqueta)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 4. Cotizaciones (tienda -> WhatsApp -> panel)
-- ---------------------------------------------------------------------
CREATE TABLE cotizacion (
  idCotizacion     INT UNSIGNED NOT NULL AUTO_INCREMENT,
  Codigo           VARCHAR(20) NULL,               -- COT-000123, lo asigna el backend tras insertar
  idCliente        INT UNSIGNED NULL,              -- se enlaza cuando el admin la procesa
  idUsuario        INT UNSIGNED NULL,              -- cuenta que la envio, si iniciaba sesion
  NombreContacto   VARCHAR(150) NOT NULL,
  TelefonoContacto VARCHAR(20)  NOT NULL,          -- E.164: +573001234567
  CorreoContacto   VARCHAR(100) NULL,
  Notas            TEXT NULL,
  CategoriaInteres VARCHAR(50)  NULL,              -- solicitud general del inicio (source web-home)
  CantidadEstimada SMALLINT UNSIGNED NULL,
  Estado           ENUM('SOLICITADA','BORRADOR','ENVIADA','ACEPTADA','RECHAZADA') NOT NULL DEFAULT 'SOLICITADA',
  Origen           ENUM('WEB_COTIZACION','WEB_HOME','ADMIN') NOT NULL DEFAULT 'WEB_COTIZACION',
  Total            DECIMAL(12,2) NOT NULL DEFAULT 0,
  CreadoEn         DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  ActualizadoEn    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (idCotizacion),
  UNIQUE KEY uq_cotizacion_codigo (Codigo),
  KEY idx_cotizacion_estado (Estado, CreadoEn),
  CONSTRAINT ck_cotizacion_total CHECK (Total >= 0),
  CONSTRAINT fk_cotizacion_cliente FOREIGN KEY (idCliente) REFERENCES clientes (idCliente),
  CONSTRAINT fk_cotizacion_usuario FOREIGN KEY (idUsuario) REFERENCES usuario (idUsuario) ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE detallecotizacion (
  idDetalleCotizacion INT UNSIGNED NOT NULL AUTO_INCREMENT,
  idCotizacion        INT UNSIGNED NOT NULL,
  idProducto          INT UNSIGNED NOT NULL,
  NombreProducto      VARCHAR(150) NOT NULL,       -- copia del nombre al cotizar
  Talla               VARCHAR(10) NULL,
  Cantidad            SMALLINT UNSIGNED NOT NULL,
  PrecioUnitario      DECIMAL(12,2) NOT NULL,      -- copia del precio al cotizar; el admin puede ajustarlo
  Subtotal            DECIMAL(14,2) GENERATED ALWAYS AS (Cantidad * PrecioUnitario) STORED,
  PRIMARY KEY (idDetalleCotizacion),
  KEY idx_detcot_cotizacion (idCotizacion),
  CONSTRAINT ck_detcot_cantidad CHECK (Cantidad BETWEEN 1 AND 99),
  CONSTRAINT ck_detcot_precio CHECK (PrecioUnitario >= 0),
  CONSTRAINT fk_detcot_cotizacion FOREIGN KEY (idCotizacion) REFERENCES cotizacion (idCotizacion) ON DELETE CASCADE,
  CONSTRAINT fk_detcot_producto FOREIGN KEY (idProducto) REFERENCES productos (idProducto),
  CONSTRAINT fk_detcot_talla FOREIGN KEY (Talla) REFERENCES talla (Etiqueta)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 5. Pedidos y pagos
-- ---------------------------------------------------------------------
CREATE TABLE metodospago (
  idMetodoPago INT UNSIGNED NOT NULL AUTO_INCREMENT,
  NombreMetodo VARCHAR(50) NOT NULL,
  EsEfectivo   TINYINT(1) NOT NULL DEFAULT 0,
  Activo       TINYINT(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (idMetodoPago),
  UNIQUE KEY uq_metodo_nombre (NombreMetodo)
) ENGINE=InnoDB;

CREATE TABLE pedido (
  idPedido         INT UNSIGNED NOT NULL AUTO_INCREMENT,
  Codigo           VARCHAR(20) NULL,               -- ORD-8901; es el id publico en /pedidos/:id
  idCliente        INT UNSIGNED NOT NULL,
  idCotizacion     INT UNSIGNED NULL,
  idUsuario        INT UNSIGNED NOT NULL,          -- admin que lo registro
  idConfeccionista INT UNSIGNED NULL,
  Uniforme         VARCHAR(150) NOT NULL DEFAULT 'Uniforme Personalizado',
  Cantidad         INT UNSIGNED NOT NULL DEFAULT 0,
  NotasMedidas     TEXT NULL,
  FechaPedido      DATE NOT NULL DEFAULT (CURRENT_DATE),
  FechaLimite      DATE NULL,
  Estado           ENUM('ACTIVO','CONFECCION','LISTO','ENTREGADO','ANULADO') NOT NULL DEFAULT 'ACTIVO',
  Total            DECIMAL(12,2) NOT NULL DEFAULT 0,   -- precio acordado (puede llevar descuento)
  CreadoEn         DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  ActualizadoEn    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (idPedido),
  UNIQUE KEY uq_pedido_codigo (Codigo),
  UNIQUE KEY uq_pedido_cotizacion (idCotizacion),  -- una cotizacion genera un solo pedido
  KEY idx_pedido_estado (Estado, FechaLimite),
  KEY idx_pedido_cliente (idCliente),
  CONSTRAINT ck_pedido_total CHECK (Total >= 0),
  CONSTRAINT ck_pedido_fechas CHECK (FechaLimite IS NULL OR FechaLimite >= FechaPedido),
  CONSTRAINT fk_pedido_cliente FOREIGN KEY (idCliente) REFERENCES clientes (idCliente),
  CONSTRAINT fk_pedido_cotizacion FOREIGN KEY (idCotizacion) REFERENCES cotizacion (idCotizacion) ON DELETE SET NULL,
  CONSTRAINT fk_pedido_usuario FOREIGN KEY (idUsuario) REFERENCES usuario (idUsuario),
  CONSTRAINT fk_pedido_confeccionista FOREIGN KEY (idConfeccionista) REFERENCES empleados (idEmpleado) ON DELETE SET NULL
) ENGINE=InnoDB;

-- Lineas comerciales (de donde sale el precio)
CREATE TABLE detallepedido (
  idDetallePedido INT UNSIGNED NOT NULL AUTO_INCREMENT,
  idPedido        INT UNSIGNED NOT NULL,
  idProducto      INT UNSIGNED NULL,               -- NULL si es un item a medida
  Descripcion     VARCHAR(200) NOT NULL,
  Cantidad        INT UNSIGNED NOT NULL,
  PrecioUnitario  DECIMAL(12,2) NOT NULL,
  Subtotal        DECIMAL(14,2) GENERATED ALWAYS AS (Cantidad * PrecioUnitario) STORED,
  PRIMARY KEY (idDetallePedido),
  KEY idx_detped_pedido (idPedido),
  CONSTRAINT ck_detped_cantidad CHECK (Cantidad > 0),
  CONSTRAINT ck_detped_precio CHECK (PrecioUnitario >= 0),
  CONSTRAINT fk_detped_pedido FOREIGN KEY (idPedido) REFERENCES pedido (idPedido) ON DELETE CASCADE,
  CONSTRAINT fk_detped_producto FOREIGN KEY (idProducto) REFERENCES productos (idProducto)
) ENGINE=InnoDB;

-- Planilla de jugadores (la pantalla detallePedido.html)
CREATE TABLE integrantepedido (
  idIntegrante  INT UNSIGNED NOT NULL AUTO_INCREMENT,
  idPedido      INT UNSIGNED NOT NULL,
  Orden         SMALLINT UNSIGNED NOT NULL DEFAULT 1,
  NombreJugador VARCHAR(150) NOT NULL,
  NumeroElegido VARCHAR(4) NULL,                   -- texto: admite "00"; sin UNIQUE a proposito
  TallaCamiseta VARCHAR(10) NOT NULL DEFAULT 'M',
  TallaPantalon VARCHAR(10) NOT NULL DEFAULT 'M',
  Posicion      ENUM('CAMPO','ARQUERO') NOT NULL DEFAULT 'CAMPO',
  Observaciones VARCHAR(255) NULL,
  PRIMARY KEY (idIntegrante),
  KEY idx_integrante_pedido (idPedido, Orden),
  CONSTRAINT fk_integrante_pedido FOREIGN KEY (idPedido) REFERENCES pedido (idPedido) ON DELETE CASCADE,
  CONSTRAINT fk_integrante_camiseta FOREIGN KEY (TallaCamiseta) REFERENCES talla (Etiqueta),
  CONSTRAINT fk_integrante_pantalon FOREIGN KEY (TallaPantalon) REFERENCES talla (Etiqueta)
) ENGINE=InnoDB;

-- Abonos. Nunca se borran: se anulan con motivo.
CREATE TABLE pago (
  idPago          INT UNSIGNED NOT NULL AUTO_INCREMENT,
  idPedido        INT UNSIGNED NOT NULL,
  idMetodoPago    INT UNSIGNED NOT NULL,
  idUsuario       INT UNSIGNED NOT NULL,           -- quien registro el cobro
  Monto           DECIMAL(12,2) NOT NULL,
  FechaHoraPago   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  Referencia      VARCHAR(100) NULL,               -- numero de transferencia, etc.
  Anulado         TINYINT(1) NOT NULL DEFAULT 0,
  MotivoAnulacion VARCHAR(255) NULL,
  AnuladoEn       DATETIME NULL,
  PRIMARY KEY (idPago),
  KEY idx_pago_pedido (idPedido),
  KEY idx_pago_fecha (FechaHoraPago),
  CONSTRAINT ck_pago_monto CHECK (Monto > 0),
  CONSTRAINT ck_pago_anulacion CHECK (Anulado = 0 OR MotivoAnulacion IS NOT NULL),
  CONSTRAINT fk_pago_pedido FOREIGN KEY (idPedido) REFERENCES pedido (idPedido),
  CONSTRAINT fk_pago_metodo FOREIGN KEY (idMetodoPago) REFERENCES metodospago (idMetodoPago),
  CONSTRAINT fk_pago_usuario FOREIGN KEY (idUsuario) REFERENCES usuario (idUsuario)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 6. Nomina y produccion
-- ---------------------------------------------------------------------
CREATE TABLE comprobantepago (
  idComprobantePago INT UNSIGNED NOT NULL AUTO_INCREMENT,
  idEmpleado        INT UNSIGNED NOT NULL,
  FechaInicio       DATE NOT NULL,
  FechaFin          DATE NOT NULL,
  TotalIngreso      DECIMAL(12,2) NOT NULL,
  TotalDeducciones  DECIMAL(12,2) NOT NULL DEFAULT 0,
  NetoPago          DECIMAL(12,2) NOT NULL,
  FechaPago         DATE NOT NULL,
  idUsuario         INT UNSIGNED NOT NULL,
  PRIMARY KEY (idComprobantePago),
  UNIQUE KEY uq_comprobante_periodo (idEmpleado, FechaInicio, FechaFin),
  CONSTRAINT ck_comprobante_fechas CHECK (FechaFin >= FechaInicio),
  CONSTRAINT ck_comprobante_neto CHECK (NetoPago = TotalIngreso - TotalDeducciones),
  CONSTRAINT fk_comprobante_empleado FOREIGN KEY (idEmpleado) REFERENCES empleados (idEmpleado),
  CONSTRAINT fk_comprobante_usuario FOREIGN KEY (idUsuario) REFERENCES usuario (idUsuario)
) ENGINE=InnoDB;

CREATE TABLE deduccionnomina (
  idDeduccion       INT UNSIGNED NOT NULL AUTO_INCREMENT,
  idComprobantePago INT UNSIGNED NOT NULL,
  Tipo              ENUM('ADELANTO','SEGURIDAD_SOCIAL','OTRO') NOT NULL DEFAULT 'OTRO',
  Concepto          VARCHAR(120) NOT NULL,
  Monto             DECIMAL(12,2) NOT NULL,
  PRIMARY KEY (idDeduccion),
  KEY idx_deduccion_comprobante (idComprobantePago),
  CONSTRAINT ck_deduccion_monto CHECK (Monto > 0),
  CONSTRAINT fk_deduccion_comprobante FOREIGN KEY (idComprobantePago) REFERENCES comprobantepago (idComprobantePago) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE adelantonomina (
  idAdelantoNomina  INT UNSIGNED NOT NULL AUTO_INCREMENT,
  idEmpleado        INT UNSIGNED NOT NULL,
  Monto             DECIMAL(12,2) NOT NULL,
  FechaSolicitud    DATE NOT NULL,
  Estado            ENUM('PENDIENTE','APROBADO','RECHAZADO','DESCONTADO') NOT NULL DEFAULT 'PENDIENTE',
  idComprobantePago INT UNSIGNED NULL,             -- comprobante donde se descuenta
  PRIMARY KEY (idAdelantoNomina),
  KEY idx_adelanto_empleado (idEmpleado, Estado),
  CONSTRAINT ck_adelanto_monto CHECK (Monto > 0),
  CONSTRAINT fk_adelanto_empleado FOREIGN KEY (idEmpleado) REFERENCES empleados (idEmpleado),
  CONSTRAINT fk_adelanto_comprobante FOREIGN KEY (idComprobantePago) REFERENCES comprobantepago (idComprobantePago) ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE detalleproduccion (
  idDetalleProduccion INT UNSIGNED NOT NULL AUTO_INCREMENT,
  idEmpleado          INT UNSIGNED NOT NULL,
  idPedido            INT UNSIGNED NULL,
  idProducto          INT UNSIGNED NULL,
  Operacion           VARCHAR(60) NOT NULL,
  CantidadElaborada   INT UNSIGNED NOT NULL,
  TarifaUnitaria      DECIMAL(12,2) NOT NULL,      -- copia de la tarifa del momento
  Subtotal            DECIMAL(14,2) GENERATED ALWAYS AS (CantidadElaborada * TarifaUnitaria) STORED,
  FechaTrabajo        DATE NOT NULL,
  idComprobantePago   INT UNSIGNED NULL,           -- NULL = aun sin pagar
  PRIMARY KEY (idDetalleProduccion),
  KEY idx_prod_empleado (idEmpleado, idComprobantePago),
  KEY idx_prod_pedido (idPedido),
  CONSTRAINT ck_prod_cantidad CHECK (CantidadElaborada > 0),
  CONSTRAINT ck_prod_tarifa CHECK (TarifaUnitaria >= 0),
  CONSTRAINT fk_prod_empleado FOREIGN KEY (idEmpleado) REFERENCES empleados (idEmpleado),
  CONSTRAINT fk_prod_pedido FOREIGN KEY (idPedido) REFERENCES pedido (idPedido) ON DELETE SET NULL,
  CONSTRAINT fk_prod_producto FOREIGN KEY (idProducto) REFERENCES productos (idProducto) ON DELETE SET NULL,
  CONSTRAINT fk_prod_comprobante FOREIGN KEY (idComprobantePago) REFERENCES comprobantepago (idComprobantePago) ON DELETE SET NULL
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 7. Insumos, compras y stock
-- ---------------------------------------------------------------------
CREATE TABLE proveedores (
  idProveedor INT UNSIGNED NOT NULL AUTO_INCREMENT,
  Nombre      VARCHAR(100) NOT NULL,
  Telefono    VARCHAR(45)  NULL,
  Nit         VARCHAR(45)  NULL,
  Activo      TINYINT(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (idProveedor),
  UNIQUE KEY uq_proveedor_nit (Nit)
) ENGINE=InnoDB;

CREATE TABLE categoriasmaterial (
  idCategoriaMaterial INT UNSIGNED NOT NULL AUTO_INCREMENT,
  NombreCategoria     VARCHAR(100) NOT NULL,
  PRIMARY KEY (idCategoriaMaterial),
  UNIQUE KEY uq_catmaterial_nombre (NombreCategoria)
) ENGINE=InnoDB;

CREATE TABLE materiales (
  idMaterial          INT UNSIGNED NOT NULL AUTO_INCREMENT,
  Codigo              VARCHAR(45)  NOT NULL,       -- FAB-001, THR-042...
  NombreMaterial      VARCHAR(150) NOT NULL,
  idCategoriaMaterial INT UNSIGNED NOT NULL,
  Unidad              VARCHAR(30)  NOT NULL,       -- Yardas, Bobinas, Unidades
  CostoUnitario       DECIMAL(12,2) NOT NULL DEFAULT 0,
  StockMinimo         DECIMAL(12,2) NULL,          -- NULL = sin alerta (como en Inventario)
  idProveedor         INT UNSIGNED NULL,           -- proveedor habitual
  Activo              TINYINT(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (idMaterial),
  UNIQUE KEY uq_material_codigo (Codigo),
  CONSTRAINT ck_material_costo CHECK (CostoUnitario >= 0 AND (StockMinimo IS NULL OR StockMinimo >= 0)),
  CONSTRAINT fk_material_categoria FOREIGN KEY (idCategoriaMaterial) REFERENCES categoriasmaterial (idCategoriaMaterial),
  CONSTRAINT fk_material_proveedor FOREIGN KEY (idProveedor) REFERENCES proveedores (idProveedor) ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE compramaterial (
  idCompraMaterial INT UNSIGNED NOT NULL AUTO_INCREMENT,
  idProveedor      INT UNSIGNED NOT NULL,
  idUsuario        INT UNSIGNED NOT NULL,
  FechaCompra      DATE NOT NULL,
  TotalCompra      DECIMAL(12,2) NOT NULL,         -- el backend valida = suma de subtotales
  PRIMARY KEY (idCompraMaterial),
  KEY idx_compra_fecha (FechaCompra),
  CONSTRAINT ck_compra_total CHECK (TotalCompra >= 0),
  CONSTRAINT fk_compra_proveedor FOREIGN KEY (idProveedor) REFERENCES proveedores (idProveedor),
  CONSTRAINT fk_compra_usuario FOREIGN KEY (idUsuario) REFERENCES usuario (idUsuario)
) ENGINE=InnoDB;

CREATE TABLE detallecompramaterial (
  idDetalleCompraMaterial INT UNSIGNED NOT NULL AUTO_INCREMENT,
  idCompraMaterial        INT UNSIGNED NOT NULL,
  idMaterial              INT UNSIGNED NOT NULL,
  Cantidad                DECIMAL(12,2) NOT NULL,
  CostoUnitario           DECIMAL(12,2) NOT NULL,
  Subtotal                DECIMAL(14,2) GENERATED ALWAYS AS (Cantidad * CostoUnitario) STORED,
  PRIMARY KEY (idDetalleCompraMaterial),
  KEY idx_detcompra_compra (idCompraMaterial),
  CONSTRAINT ck_detcompra_valores CHECK (Cantidad > 0 AND CostoUnitario >= 0),
  CONSTRAINT fk_detcompra_compra FOREIGN KEY (idCompraMaterial) REFERENCES compramaterial (idCompraMaterial) ON DELETE CASCADE,
  CONSTRAINT fk_detcompra_material FOREIGN KEY (idMaterial) REFERENCES materiales (idMaterial)
) ENGINE=InnoDB;

-- Receta: cuanto material lleva cada producto (antes llamada "inventario")
CREATE TABLE recetaproducto (
  idProducto       INT UNSIGNED NOT NULL,
  idMaterial       INT UNSIGNED NOT NULL,
  CantidadNecesaria DECIMAL(12,3) NOT NULL,
  PRIMARY KEY (idProducto, idMaterial),
  CONSTRAINT ck_receta_cantidad CHECK (CantidadNecesaria > 0),
  CONSTRAINT fk_receta_producto FOREIGN KEY (idProducto) REFERENCES productos (idProducto) ON DELETE CASCADE,
  CONSTRAINT fk_receta_material FOREIGN KEY (idMaterial) REFERENCES materiales (idMaterial)
) ENGINE=InnoDB;

-- Libro de movimientos: stock = SUM(Cantidad). Entradas (+) y salidas (-).
CREATE TABLE movimientomaterial (
  idMovimiento            INT UNSIGNED NOT NULL AUTO_INCREMENT,
  idMaterial              INT UNSIGNED NOT NULL,
  Tipo                    ENUM('INICIAL','COMPRA','CONSUMO','AJUSTE') NOT NULL,  -- CONSUMO: pantalla Consumo de Materiales
  Cantidad                DECIMAL(12,2) NOT NULL,   -- entradas (+), salidas (-)
  CostoUnitario           DECIMAL(12,2) NULL,       -- costo del material en ese momento
  idDetalleCompraMaterial INT UNSIGNED NULL,
  idPedido                INT UNSIGNED NULL,       -- NULL = "uso general (sin pedido)"
  idUsuario               INT UNSIGNED NOT NULL,
  FechaHora               DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  Nota                    VARCHAR(255) NULL,
  PRIMARY KEY (idMovimiento),
  KEY idx_mov_material (idMaterial, FechaHora),
  CONSTRAINT ck_mov_cantidad CHECK (Cantidad <> 0),
  CONSTRAINT fk_mov_material FOREIGN KEY (idMaterial) REFERENCES materiales (idMaterial),
  CONSTRAINT fk_mov_detcompra FOREIGN KEY (idDetalleCompraMaterial) REFERENCES detallecompramaterial (idDetalleCompraMaterial) ON DELETE SET NULL,
  CONSTRAINT fk_mov_pedido FOREIGN KEY (idPedido) REFERENCES pedido (idPedido) ON DELETE SET NULL,
  CONSTRAINT fk_mov_usuario FOREIGN KEY (idUsuario) REFERENCES usuario (idUsuario)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 8. Caja y gastos
-- ---------------------------------------------------------------------
CREATE TABLE categoriagasto (
  idCategoriaGasto INT UNSIGNED NOT NULL AUTO_INCREMENT,
  NombreCategoria  VARCHAR(60) NOT NULL,
  PRIMARY KEY (idCategoriaGasto),
  UNIQUE KEY uq_catgasto_nombre (NombreCategoria)
) ENGINE=InnoDB;

CREATE TABLE cierrecaja (
  idCierreCaja         INT UNSIGNED NOT NULL AUTO_INCREMENT,
  FechaCierre          DATE NOT NULL,
  idUsuario            INT UNSIGNED NOT NULL,
  TotalIngresosDiarios DECIMAL(12,2) NOT NULL,     -- copia del dia cerrado (no se recalcula)
  TotalGastosDiarios   DECIMAL(12,2) NOT NULL,
  SaldoEsperado        DECIMAL(12,2) NOT NULL,
  TotalFisicoContado   DECIMAL(12,2) NOT NULL,
  DiferenciaCuadre     DECIMAL(12,2) NOT NULL,
  Cuadrada             TINYINT(1) NOT NULL,
  Observaciones        TEXT NULL,
  CerradoEn            DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (idCierreCaja),
  UNIQUE KEY uq_cierre_fecha (FechaCierre),        -- un cierre por dia
  CONSTRAINT fk_cierre_usuario FOREIGN KEY (idUsuario) REFERENCES usuario (idUsuario)
) ENGINE=InnoDB;

-- Arqueo por medio de pago (Efectivo, Nequi, Daviplata, Bancolombia)
CREATE TABLE cierrecajadetalle (
  idCierreCaja INT UNSIGNED NOT NULL,
  idMetodoPago INT UNSIGNED NOT NULL,
  Registrado   DECIMAL(12,2) NOT NULL,
  Fisico       DECIMAL(12,2) NOT NULL,
  Diferencia   DECIMAL(12,2) GENERATED ALWAYS AS (Fisico - Registrado) STORED,
  PRIMARY KEY (idCierreCaja, idMetodoPago),
  CONSTRAINT fk_cierredet_cierre FOREIGN KEY (idCierreCaja) REFERENCES cierrecaja (idCierreCaja) ON DELETE CASCADE,
  CONSTRAINT fk_cierredet_metodo FOREIGN KEY (idMetodoPago) REFERENCES metodospago (idMetodoPago)
) ENGINE=InnoDB;

CREATE TABLE gastooperativo (
  idGastoOperativo INT UNSIGNED NOT NULL AUTO_INCREMENT,
  Concepto         VARCHAR(150) NOT NULL,
  idCategoriaGasto INT UNSIGNED NOT NULL,
  Monto            DECIMAL(12,2) NOT NULL,
  FechaHoraGasto   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  SoporteRuta      VARCHAR(255) NULL,
  idUsuario        INT UNSIGNED NOT NULL,
  idCierreCaja     INT UNSIGNED NULL,              -- se llena al cerrar el dia
  PRIMARY KEY (idGastoOperativo),
  KEY idx_gasto_fecha (FechaHoraGasto),
  CONSTRAINT ck_gasto_monto CHECK (Monto > 0),
  CONSTRAINT fk_gasto_categoria FOREIGN KEY (idCategoriaGasto) REFERENCES categoriagasto (idCategoriaGasto),
  CONSTRAINT fk_gasto_usuario FOREIGN KEY (idUsuario) REFERENCES usuario (idUsuario),
  CONSTRAINT fk_gasto_cierre FOREIGN KEY (idCierreCaja) REFERENCES cierrecaja (idCierreCaja) ON DELETE SET NULL
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 9. Configuracion de la empresa (pantalla configuracionAdmin)
-- ---------------------------------------------------------------------
CREATE TABLE configuracion (
  Clave         VARCHAR(60)  NOT NULL,
  Valor         VARCHAR(500) NULL,
  ActualizadoEn DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (Clave)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 10. Datos de referencia (necesarios para operar; NO son datos de demo)
-- ---------------------------------------------------------------------
INSERT INTO talla (Etiqueta, Orden) VALUES ('S',1), ('M',2), ('L',3), ('XL',4);

INSERT INTO categorias (NombreCategoria, Slug) VALUES
  ('Uniformes de fútbol','futbol'),
  ('Uniformes de baloncesto','baloncesto'),
  ('Uniformes de voleibol','voleibol'),
  ('Uniformes escolares','escolares');

INSERT INTO metodospago (NombreMetodo, EsEfectivo) VALUES
  ('Efectivo',1), ('Nequi',0), ('Daviplata',0), ('Bancolombia',0);

INSERT INTO categoriagasto (NombreCategoria) VALUES
  ('Mantenimiento'), ('Logística'), ('Marketing'), ('Software'), ('Servicios'), ('Otros');

INSERT INTO categoriasmaterial (NombreCategoria) VALUES ('Tela'), ('Hilo'), ('Herrajes');

-- ---------------------------------------------------------------------
-- 11. Vistas (los numeros que antes se guardaban y se desincronizaban)
-- ---------------------------------------------------------------------

-- Saldo y estado de pago por pedido (pagos anulados no cuentan)
CREATE VIEW v_pedido_saldo AS
SELECT t.*,
       GREATEST(t.Total - t.Abonado, 0) AS Saldo,
       CASE
         WHEN t.Total > 0 AND t.Abonado >= t.Total THEN 'PAGADO'
         WHEN t.Abonado > 0 THEN 'ABONADO'
         ELSE 'PENDIENTE'
       END AS EstadoPago
FROM (
  SELECT p.idPedido, p.Codigo, p.idCliente, p.Estado, p.Total,
         COALESCE(SUM(CASE WHEN pg.Anulado = 0 THEN pg.Monto END), 0) AS Abonado
  FROM pedido p
  LEFT JOIN pago pg ON pg.idPedido = p.idPedido
  GROUP BY p.idPedido, p.Codigo, p.idCliente, p.Estado, p.Total
) t;

-- Stock actual y alerta (Critico cuando hay minimo y stock < minimo, como Inventario)
CREATE VIEW v_stock_material AS
SELECT m.idMaterial, m.Codigo, m.NombreMaterial, m.Unidad, m.CostoUnitario, m.StockMinimo,
       COALESCE(SUM(mv.Cantidad), 0) AS Stock,
       CASE WHEN m.StockMinimo IS NOT NULL AND COALESCE(SUM(mv.Cantidad), 0) < m.StockMinimo THEN 'CRITICO' ELSE 'ADECUADO' END AS Estado
FROM materiales m
LEFT JOIN movimientomaterial mv ON mv.idMaterial = m.idMaterial
GROUP BY m.idMaterial, m.Codigo, m.NombreMaterial, m.Unidad, m.CostoUnitario, m.StockMinimo;

-- Ingresos por dia y medio de pago (alimenta el cierre de caja)
CREATE VIEW v_ingresos_dia AS
SELECT DATE(pg.FechaHoraPago) AS Fecha,
       pg.idMetodoPago, mp.NombreMetodo,
       SUM(pg.Monto) AS Total,
       COUNT(*) AS NumPagos
FROM pago pg
JOIN metodospago mp ON mp.idMetodoPago = pg.idMetodoPago
WHERE pg.Anulado = 0
GROUP BY DATE(pg.FechaHoraPago), pg.idMetodoPago, mp.NombreMetodo;

-- Resumen mensual para Reportes. Nomina = lo devengado (TotalIngreso).
CREATE VIEW v_resumen_mensual AS
SELECT x.Mes,
       SUM(x.Ingresos)         AS Ingresos,
       SUM(x.GastosOperativos) AS GastosOperativos,
       SUM(x.Nomina)           AS Nomina,
       SUM(x.ComprasMaterial)  AS ComprasMaterial,
       SUM(x.Ingresos) - SUM(x.GastosOperativos) - SUM(x.Nomina) - SUM(x.ComprasMaterial) AS UtilidadNeta
FROM (
  SELECT DATE_FORMAT(FechaHoraPago,'%Y-%m') AS Mes, Monto AS Ingresos,
         0 AS GastosOperativos, 0 AS Nomina, 0 AS ComprasMaterial
  FROM pago WHERE Anulado = 0
  UNION ALL
  SELECT DATE_FORMAT(FechaHoraGasto,'%Y-%m'), 0, Monto, 0, 0 FROM gastooperativo
  UNION ALL
  SELECT DATE_FORMAT(FechaPago,'%Y-%m'), 0, 0, TotalIngreso, 0 FROM comprobantepago
  UNION ALL
  SELECT DATE_FORMAT(FechaCompra,'%Y-%m'), 0, 0, 0, TotalCompra FROM compramaterial
) x
GROUP BY x.Mes;
