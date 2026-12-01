-- =====================================================================
-- V3__datos_demo.sql — DATOS DE DEMOSTRACION
-- Montos en COP. Nomina y cierre de caja no llevan datos de ejemplo: se
-- agregan cuando esas pantallas tengan API y se confirmen sus reglas.
-- =====================================================================
SET @admin = (SELECT idUsuario FROM usuario WHERE Correo = 'admin@sammysports.com');

-- Productos: los 16 del catalogo (Slug = productId de LEEME.md)
INSERT INTO productos (Codigo, Slug, NombreProducto, PrecioUnitario, idCategoria)
SELECT v.Codigo, v.Slug, v.Nombre, v.Precio, c.idCategoria
FROM (
  SELECT 'FUT-001' AS Codigo, 'tercer-uniforme-junior' AS Slug, 'Tercer Uniforme Junior' AS Nombre, 85000 AS Precio, 'futbol' AS Cat
  UNION ALL SELECT 'FUT-002','uniforme-america','Uniforme America',50000,'futbol'
  UNION ALL SELECT 'FUT-003','uniforme-atletico-de-madrid','Uniforme Atletico de Madrid',50000,'futbol'
  UNION ALL SELECT 'FUT-004','uniforme-barcelona','Uniforme Barcelona',50000,'futbol'
  UNION ALL SELECT 'FUT-005','uniforme-real-madrid','Uniforme Real Madrid',50000,'futbol'
  UNION ALL SELECT 'BAL-001','uniforme-los-angeles-lakers','Uniforme Los Angeles Lakers',50000,'baloncesto'
  UNION ALL SELECT 'BAL-002','uniforme-chicago-bulls','Uniforme Chicago Bulls',50000,'baloncesto'
  UNION ALL SELECT 'BAL-003','uniforme-boston-celtics','Uniforme Boston Celtics',50000,'baloncesto'
  UNION ALL SELECT 'BAL-004','uniforme-golden-state-warriors','Uniforme Golden State Warriors',50000,'baloncesto'
  UNION ALL SELECT 'BAL-005','uniforme-new-york-knicks','Uniforme New York Knicks',50000,'baloncesto'
  UNION ALL SELECT 'VOL-001','uniforme-seleccion-colombia','Uniforme Seleccion Colombia',50000,'voleibol'
  UNION ALL SELECT 'VOL-002','uniforme-seleccion-japonesa','Uniforme Seleccion Japonesa',50000,'voleibol'
  UNION ALL SELECT 'VOL-003','uniforme-seleccion-brasilena','Uniforme Seleccion Brasileña',50000,'voleibol'
  UNION ALL SELECT 'ESC-001','uniforme-escolar-colegio1','Uniforme Escolar Colegio1',50000,'escolares'
  UNION ALL SELECT 'ESC-002','uniforme-escolar-colegio2','Uniforme Escolar Colegio2',50000,'escolares'
  UNION ALL SELECT 'ESC-003','uniforme-escolar-colegio3','Uniforme Escolar Colegio3',50000,'escolares'
) v
JOIN categorias c ON c.Slug = v.Cat;

-- Clientes y personal
INSERT INTO clientes (Nombre, Telefono) VALUES
  ('Metro FC',          '+573001110001'),
  ('City High Track',   '+573001110002'),
  ('Valley Volleyball', '+573001110003');

INSERT INTO empleados (Codigo, Nombre, Apellido, Operacion, TarifaUnitaria) VALUES
  ('SS-042', 'Juan',  'Pérez',   'Corte',      2500),
  ('SS-043', 'Marta', 'Gómez',   'Costura',    3500),
  ('SS-044', 'Luis',  'Ramírez', 'Ensamblaje', 3000);

-- Pedidos: uno en confeccion con abono parcial, uno listo con abono parcial, uno entregado y pagado
INSERT INTO pedido (Codigo, idCliente, idUsuario, idConfeccionista, Uniforme, Cantidad, FechaPedido, FechaLimite, Estado, Total)
VALUES
  ('ORD-8901', (SELECT idCliente FROM clientes WHERE Nombre = 'Metro FC'), @admin,
     (SELECT idEmpleado FROM empleados WHERE Codigo = 'SS-043'), 'Kits de Local', 24,
     '2026-11-01', '2026-12-05', 'CONFECCION', 1200000),
  ('ORD-8902', (SELECT idCliente FROM clientes WHERE Nombre = 'City High Track'), @admin,
     (SELECT idEmpleado FROM empleados WHERE Codigo = 'SS-044'), 'Calentamientos', 40,
     '2026-11-05', '2026-12-10', 'LISTO', 900000),
  ('ORD-8895', (SELECT idCliente FROM clientes WHERE Nombre = 'Valley Volleyball'), @admin,
     (SELECT idEmpleado FROM empleados WHERE Codigo = 'SS-043'), 'Camisetas', 15,
     '2026-10-20', '2026-11-10', 'ENTREGADO', 600000);

INSERT INTO detallepedido (idPedido, Descripcion, Cantidad, PrecioUnitario) VALUES
  ((SELECT idPedido FROM pedido WHERE Codigo = 'ORD-8901'), 'Kit de local',    24, 50000),
  ((SELECT idPedido FROM pedido WHERE Codigo = 'ORD-8902'), 'Calentamiento',   40, 22500),
  ((SELECT idPedido FROM pedido WHERE Codigo = 'ORD-8895'), 'Camiseta',        15, 40000);

INSERT INTO integrantepedido (idPedido, Orden, NombreJugador, NumeroElegido, TallaCamiseta, TallaPantalon, Posicion, Observaciones)
VALUES
  ((SELECT idPedido FROM pedido WHERE Codigo = 'ORD-8901'), 1, 'Juan Pérez',    '10', 'M', 'M', 'CAMPO',   NULL),
  ((SELECT idPedido FROM pedido WHERE Codigo = 'ORD-8901'), 2, 'Carlos Gómez',  '1',  'L', 'L', 'ARQUERO', 'Manga larga'),
  ((SELECT idPedido FROM pedido WHERE Codigo = 'ORD-8901'), 3, 'Diego Ruiz',    '7',  'M', 'L', 'CAMPO',   NULL);

-- Pagos: ORD-8901 abonado 600.000, ORD-8902 abonado 450.000, ORD-8895 pagado 600.000
INSERT INTO pago (idPedido, idMetodoPago, idUsuario, Monto, FechaHoraPago, Referencia) VALUES
  ((SELECT idPedido FROM pedido WHERE Codigo = 'ORD-8901'), (SELECT idMetodoPago FROM metodospago WHERE NombreMetodo = 'Nequi'),       @admin, 400000, '2026-11-02 10:15:00', 'NEQ-0001'),
  ((SELECT idPedido FROM pedido WHERE Codigo = 'ORD-8901'), (SELECT idMetodoPago FROM metodospago WHERE NombreMetodo = 'Efectivo'),    @admin, 200000, '2026-11-10 16:40:00', NULL),
  ((SELECT idPedido FROM pedido WHERE Codigo = 'ORD-8902'), (SELECT idMetodoPago FROM metodospago WHERE NombreMetodo = 'Bancolombia'), @admin, 450000, '2026-11-24 15:10:00', 'BCO-7781'),
  ((SELECT idPedido FROM pedido WHERE Codigo = 'ORD-8895'), (SELECT idMetodoPago FROM metodospago WHERE NombreMetodo = 'Efectivo'),    @admin, 300000, '2026-10-21 09:05:00', NULL),
  ((SELECT idPedido FROM pedido WHERE Codigo = 'ORD-8895'), (SELECT idMetodoPago FROM metodospago WHERE NombreMetodo = 'Nequi'),       @admin, 300000, '2026-11-24 11:30:00', 'NEQ-0002');

-- Insumos: proveedores, materiales, stock inicial y un consumo
INSERT INTO proveedores (Nombre) VALUES ('Apex Textiles'), ('Global Threads Inc.'), ('SecureFasteners');

INSERT INTO materiales (Codigo, NombreMaterial, idCategoriaMaterial, Unidad, CostoUnitario, StockMinimo, idProveedor) VALUES
  ('FAB-001', 'Malla de Rendimiento - Azul',          (SELECT idCategoriaMaterial FROM categoriasmaterial WHERE NombreCategoria = 'Tela'),     'Yardas',   12000, 50,   (SELECT idProveedor FROM proveedores WHERE Nombre = 'Apex Textiles')),
  ('THR-042', 'Hilo de Alta Resistencia - Blanco',    (SELECT idCategoriaMaterial FROM categoriasmaterial WHERE NombreCategoria = 'Hilo'),     'Bobinas',   3500, 50,   (SELECT idProveedor FROM proveedores WHERE Nombre = 'Global Threads Inc.')),
  ('ZIP-105', 'Cremallera Impermeable 24" - Negra',   (SELECT idCategoriaMaterial FROM categoriasmaterial WHERE NombreCategoria = 'Herrajes'), 'Unidades',  2500, NULL, (SELECT idProveedor FROM proveedores WHERE Nombre = 'SecureFasteners'));

INSERT INTO movimientomaterial (idMaterial, Tipo, Cantidad, CostoUnitario, idPedido, idUsuario, FechaHora, Nota) VALUES
  ((SELECT idMaterial FROM materiales WHERE Codigo = 'FAB-001'), 'INICIAL',  450,  12000, NULL, @admin, '2026-11-01 08:00:00', 'Stock inicial'),
  ((SELECT idMaterial FROM materiales WHERE Codigo = 'THR-042'), 'INICIAL',   12,   3500, NULL, @admin, '2026-11-01 08:00:00', 'Stock inicial'),
  ((SELECT idMaterial FROM materiales WHERE Codigo = 'ZIP-105'), 'INICIAL', 1200,   2500, NULL, @admin, '2026-11-01 08:00:00', 'Stock inicial'),
  ((SELECT idMaterial FROM materiales WHERE Codigo = 'FAB-001'), 'CONSUMO',  -20,  12000, (SELECT idPedido FROM pedido WHERE Codigo = 'ORD-8901'), @admin, '2026-11-03 10:00:00', 'Camisetas titulares talla M');

-- Gastos operativos
INSERT INTO gastooperativo (Concepto, idCategoriaGasto, Monto, FechaHoraGasto, idUsuario) VALUES
  ('Mantenimiento máquina de coser', (SELECT idCategoriaGasto FROM categoriagasto WHERE NombreCategoria = 'Mantenimiento'), 120000, '2026-11-20 09:30:00', @admin),
  ('Transporte de telas',            (SELECT idCategoriaGasto FROM categoriagasto WHERE NombreCategoria = 'Logística'),     45000, '2026-11-22 14:00:00', @admin);

-- Cotizaciones recibidas desde la tienda
INSERT INTO cotizacion (Codigo, NombreContacto, TelefonoContacto, Notas, CategoriaInteres, CantidadEstimada, Estado, Origen, Total) VALUES
  ('COT-000001', 'Ana García',     '+573001234567', 'Colores del equipo: azul y blanco', NULL,     NULL, 'SOLICITADA', 'WEB_COTIZACION', 150000),
  ('COT-000002', 'Carlos Mendoza', '+573009876543', NULL,                                'futbol', 40,   'SOLICITADA', 'WEB_HOME',              0);

INSERT INTO detallecotizacion (idCotizacion, idProducto, NombreProducto, Talla, Cantidad, PrecioUnitario) VALUES
  ((SELECT idCotizacion FROM cotizacion WHERE Codigo = 'COT-000001'),
   (SELECT idProducto FROM productos WHERE Slug = 'uniforme-america'), 'Uniforme America', 'L', 3, 50000);

INSERT INTO configuracion (Clave, Valor) VALUES
  ('empresa.nombre',   'Sammy Sports'),
  ('empresa.whatsapp', '573247673451');
