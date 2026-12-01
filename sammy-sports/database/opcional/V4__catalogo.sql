-- =====================================================================
-- V4__catalogo.sql — Descripciones e imagenes de los 16 productos del catalogo.
-- Ejecutar DESPUES de V3 (necesita los productos). Es idempotente: se puede repetir.
-- A partir de aqui el catalogo de la tienda sale de MySQL; el admin lo edita desde el panel.
-- =====================================================================

UPDATE productos SET Descripcion = 'Pensada para el máximo rendimiento: tela que evacua la humedad para mantenerte fresco bajo presión, con un corte ligero que da total movilidad en la cancha. Ideal para entrenamientos intensos y días de partido.' WHERE Slug = 'tercer-uniforme-junior';
UPDATE productos SET Descripcion = 'Pensada para el máximo rendimiento: tela que evacua la humedad para mantenerte fresco bajo presión, con un corte ligero que da total movilidad en la cancha. Ideal para entrenamientos intensos y días de partido.' WHERE Slug = 'uniforme-america';
UPDATE productos SET Descripcion = 'Pensada para el máximo rendimiento: tela que evacua la humedad para mantenerte fresco bajo presión, con un corte ligero que da total movilidad en la cancha. Ideal para entrenamientos intensos y días de partido.' WHERE Slug = 'uniforme-atletico-de-madrid';
UPDATE productos SET Descripcion = 'Pensada para el máximo rendimiento: tela que evacua la humedad para mantenerte fresco bajo presión, con un corte ligero que da total movilidad en la cancha. Ideal para entrenamientos intensos y días de partido.' WHERE Slug = 'uniforme-barcelona';
UPDATE productos SET Descripcion = 'Pensada para el máximo rendimiento: tela que evacua la humedad para mantenerte fresco bajo presión, con un corte ligero que da total movilidad en la cancha. Ideal para entrenamientos intensos y días de partido.' WHERE Slug = 'uniforme-real-madrid';
UPDATE productos SET Descripcion = 'Pensada para el máximo rendimiento: tela que evacua la humedad para mantenerte fresco bajo presión, con un corte ligero que da total movilidad en la cancha. Ideal para entrenamientos intensos y días de partido.' WHERE Slug = 'uniforme-los-angeles-lakers';
UPDATE productos SET Descripcion = 'Pensada para el máximo rendimiento: tela que evacua la humedad para mantenerte fresco bajo presión, con un corte ligero que da total movilidad en la cancha. Ideal para entrenamientos intensos y días de partido.' WHERE Slug = 'uniforme-chicago-bulls';
UPDATE productos SET Descripcion = 'Pensada para el máximo rendimiento: tela que evacua la humedad para mantenerte fresco bajo presión, con un corte ligero que da total movilidad en la cancha. Ideal para entrenamientos intensos y días de partido.' WHERE Slug = 'uniforme-boston-celtics';
UPDATE productos SET Descripcion = 'Pensada para el máximo rendimiento: tela que evacua la humedad para mantenerte fresco bajo presión, con un corte ligero que da total movilidad en la cancha. Ideal para entrenamientos intensos y días de partido.' WHERE Slug = 'uniforme-golden-state-warriors';
UPDATE productos SET Descripcion = 'Pensada para el máximo rendimiento: tela que evacua la humedad para mantenerte fresco bajo presión, con un corte ligero que da total movilidad en la cancha. Ideal para entrenamientos intensos y días de partido.' WHERE Slug = 'uniforme-new-york-knicks';
UPDATE productos SET Descripcion = 'Conjunto deportivo de voleibol 100% sublimado en los colores de Colombia (amarillo, azul y rojo), compuesto por camiseta sin mangas (esqueleto) y pantaloneta a juego con diseño gráfico temático de identidad nacional.' WHERE Slug = 'uniforme-seleccion-colombia';
UPDATE productos SET Descripcion = 'Línea de camisetas deportivas de voleibol sublimadas inspiradas en la estética de Japón, disponible en tres variantes de color (blanco, rojo y negro), con corte de manga corta, cuello en V y paneles geométricos en contraste.' WHERE Slug = 'uniforme-seleccion-japonesa';
UPDATE productos SET Descripcion = 'Línea de camisetas deportivas de voleibol sin mangas (esqueleto) sublimadas inspiradas en la estética de Brasil, disponible en tres variantes de color (amarilla, blanca y azul), con cuello redondo y textura gráfica sutil en el tejido.' WHERE Slug = 'uniforme-seleccion-brasilena';
UPDATE productos SET Descripcion = 'Conjunto de uniforme escolar formal en azul marino con contraste en gris, compuesto por blazer estructurado, camisa blanca y prenda inferior adaptada a cada corte (pantalón o falda plisada), con accesorios coordinados a rayas diagonales.' WHERE Slug = 'uniforme-escolar-colegio1';
UPDATE productos SET Descripcion = 'Conjunto de uniforme escolar de diario en blanco, rojo y azul marino, compuesto por camiseta tipo polo con detalles en contraste y prenda inferior adaptada según el corte (falda escocesa plisada o pantalón tipo cargo).' WHERE Slug = 'uniforme-escolar-colegio2';
UPDATE productos SET Descripcion = 'Conjunto de uniforme escolar de diario o deporte en azul celeste/gris claro, azul marino, negro y amarillo, compuesto por camiseta tipo polo con paneles en contraste y pantalón tipo sudadera con franja lateral.' WHERE Slug = 'uniforme-escolar-colegio3';

DELETE pi FROM productoimagen pi JOIN productos p ON p.idProducto = pi.idProducto WHERE p.Slug IN ('tercer-uniforme-junior', 'uniforme-america', 'uniforme-atletico-de-madrid', 'uniforme-barcelona', 'uniforme-real-madrid', 'uniforme-los-angeles-lakers', 'uniforme-chicago-bulls', 'uniforme-boston-celtics', 'uniforme-golden-state-warriors', 'uniforme-new-york-knicks', 'uniforme-seleccion-colombia', 'uniforme-seleccion-japonesa', 'uniforme-seleccion-brasilena', 'uniforme-escolar-colegio1', 'uniforme-escolar-colegio2', 'uniforme-escolar-colegio3');
INSERT INTO productoimagen (idProducto, Ruta, Orden, EsPrincipal)
SELECT p.idProducto, v.Ruta, v.Orden, v.Orden = 1
FROM (
  SELECT 'tercer-uniforme-junior' AS Slug, 'img/futbol/junior/camisa1.png' AS Ruta, 1 AS Orden
  UNION ALL   SELECT 'tercer-uniforme-junior' AS Slug, 'img/futbol/junior/camisa2.png' AS Ruta, 2 AS Orden
  UNION ALL   SELECT 'tercer-uniforme-junior' AS Slug, 'img/futbol/junior/camisa3.png' AS Ruta, 3 AS Orden
  UNION ALL   SELECT 'tercer-uniforme-junior' AS Slug, 'img/futbol/junior/camisa1.4.png' AS Ruta, 4 AS Orden
  UNION ALL   SELECT 'tercer-uniforme-junior' AS Slug, 'img/futbol/junior/camisa4.png' AS Ruta, 5 AS Orden
  UNION ALL   SELECT 'uniforme-america' AS Slug, 'img/futbol/America/america1.png' AS Ruta, 1 AS Orden
  UNION ALL   SELECT 'uniforme-america' AS Slug, 'img/futbol/America/america2.png' AS Ruta, 2 AS Orden
  UNION ALL   SELECT 'uniforme-america' AS Slug, 'img/futbol/America/america3.png' AS Ruta, 3 AS Orden
  UNION ALL   SELECT 'uniforme-america' AS Slug, 'img/futbol/America/america4.png' AS Ruta, 4 AS Orden
  UNION ALL   SELECT 'uniforme-america' AS Slug, 'img/futbol/America/america5.png' AS Ruta, 5 AS Orden
  UNION ALL   SELECT 'uniforme-atletico-de-madrid' AS Slug, 'img/futbol/Atleti/atleti1.png' AS Ruta, 1 AS Orden
  UNION ALL   SELECT 'uniforme-atletico-de-madrid' AS Slug, 'img/futbol/Atleti/atleti2.jpg' AS Ruta, 2 AS Orden
  UNION ALL   SELECT 'uniforme-atletico-de-madrid' AS Slug, 'img/futbol/Atleti/atleti3.jpg' AS Ruta, 3 AS Orden
  UNION ALL   SELECT 'uniforme-atletico-de-madrid' AS Slug, 'img/futbol/Atleti/atleti4.jpg' AS Ruta, 4 AS Orden
  UNION ALL   SELECT 'uniforme-atletico-de-madrid' AS Slug, 'img/futbol/Atleti/atleti5.png' AS Ruta, 5 AS Orden
  UNION ALL   SELECT 'uniforme-barcelona' AS Slug, 'img/futbol/Barcelona/barca1.png' AS Ruta, 1 AS Orden
  UNION ALL   SELECT 'uniforme-barcelona' AS Slug, 'img/futbol/Barcelona/barca2.png' AS Ruta, 2 AS Orden
  UNION ALL   SELECT 'uniforme-barcelona' AS Slug, 'img/futbol/Barcelona/barca3.png' AS Ruta, 3 AS Orden
  UNION ALL   SELECT 'uniforme-barcelona' AS Slug, 'img/futbol/Barcelona/barca4.png' AS Ruta, 4 AS Orden
  UNION ALL   SELECT 'uniforme-barcelona' AS Slug, 'img/futbol/Barcelona/barca5.png' AS Ruta, 5 AS Orden
  UNION ALL   SELECT 'uniforme-real-madrid' AS Slug, 'img/futbol/realmadrid/madrid1.png' AS Ruta, 1 AS Orden
  UNION ALL   SELECT 'uniforme-real-madrid' AS Slug, 'img/futbol/realmadrid/madrid2.png' AS Ruta, 2 AS Orden
  UNION ALL   SELECT 'uniforme-real-madrid' AS Slug, 'img/futbol/realmadrid/madrid3.png' AS Ruta, 3 AS Orden
  UNION ALL   SELECT 'uniforme-real-madrid' AS Slug, 'img/futbol/realmadrid/madrid4.png' AS Ruta, 4 AS Orden
  UNION ALL   SELECT 'uniforme-real-madrid' AS Slug, 'img/futbol/realmadrid/madrid5.png' AS Ruta, 5 AS Orden
  UNION ALL   SELECT 'uniforme-los-angeles-lakers' AS Slug, 'img/baloncesto/lakers/lakers1.jpg' AS Ruta, 1 AS Orden
  UNION ALL   SELECT 'uniforme-los-angeles-lakers' AS Slug, 'img/baloncesto/lakers/lakers2.jpg' AS Ruta, 2 AS Orden
  UNION ALL   SELECT 'uniforme-los-angeles-lakers' AS Slug, 'img/baloncesto/lakers/lakers3.avif' AS Ruta, 3 AS Orden
  UNION ALL   SELECT 'uniforme-los-angeles-lakers' AS Slug, 'img/baloncesto/lakers/lakers4.png' AS Ruta, 4 AS Orden
  UNION ALL   SELECT 'uniforme-los-angeles-lakers' AS Slug, 'img/baloncesto/lakers/lakers5.jpg' AS Ruta, 5 AS Orden
  UNION ALL   SELECT 'uniforme-chicago-bulls' AS Slug, 'img/baloncesto/bulls/bulls1.png' AS Ruta, 1 AS Orden
  UNION ALL   SELECT 'uniforme-chicago-bulls' AS Slug, 'img/baloncesto/bulls/bulls2.jpg' AS Ruta, 2 AS Orden
  UNION ALL   SELECT 'uniforme-chicago-bulls' AS Slug, 'img/baloncesto/bulls/bulls3.avif' AS Ruta, 3 AS Orden
  UNION ALL   SELECT 'uniforme-chicago-bulls' AS Slug, 'img/baloncesto/bulls/bulls4.jpg' AS Ruta, 4 AS Orden
  UNION ALL   SELECT 'uniforme-chicago-bulls' AS Slug, 'img/baloncesto/bulls/bulls5.jpg' AS Ruta, 5 AS Orden
  UNION ALL   SELECT 'uniforme-boston-celtics' AS Slug, 'img/baloncesto/celtics/celtics1.webp' AS Ruta, 1 AS Orden
  UNION ALL   SELECT 'uniforme-boston-celtics' AS Slug, 'img/baloncesto/celtics/celtics2.jpg' AS Ruta, 2 AS Orden
  UNION ALL   SELECT 'uniforme-boston-celtics' AS Slug, 'img/baloncesto/celtics/celtics3.jpg' AS Ruta, 3 AS Orden
  UNION ALL   SELECT 'uniforme-boston-celtics' AS Slug, 'img/baloncesto/celtics/celtics4.jpg' AS Ruta, 4 AS Orden
  UNION ALL   SELECT 'uniforme-boston-celtics' AS Slug, 'img/baloncesto/celtics/celtics5.jpg' AS Ruta, 5 AS Orden
  UNION ALL   SELECT 'uniforme-golden-state-warriors' AS Slug, 'img/baloncesto/goldens/goldens1.jpg' AS Ruta, 1 AS Orden
  UNION ALL   SELECT 'uniforme-golden-state-warriors' AS Slug, 'img/baloncesto/goldens/goldens2.webp' AS Ruta, 2 AS Orden
  UNION ALL   SELECT 'uniforme-golden-state-warriors' AS Slug, 'img/baloncesto/goldens/goldens3.avif' AS Ruta, 3 AS Orden
  UNION ALL   SELECT 'uniforme-golden-state-warriors' AS Slug, 'img/baloncesto/goldens/goldens4.webp' AS Ruta, 4 AS Orden
  UNION ALL   SELECT 'uniforme-golden-state-warriors' AS Slug, 'img/baloncesto/goldens/goldens5.jpg' AS Ruta, 5 AS Orden
  UNION ALL   SELECT 'uniforme-new-york-knicks' AS Slug, 'img/baloncesto/knicks/knicks1.jpg' AS Ruta, 1 AS Orden
  UNION ALL   SELECT 'uniforme-new-york-knicks' AS Slug, 'img/baloncesto/knicks/knicks2.jpg' AS Ruta, 2 AS Orden
  UNION ALL   SELECT 'uniforme-new-york-knicks' AS Slug, 'img/baloncesto/knicks/knicks3.avif' AS Ruta, 3 AS Orden
  UNION ALL   SELECT 'uniforme-new-york-knicks' AS Slug, 'img/baloncesto/knicks/knicks4.jpg' AS Ruta, 4 AS Orden
  UNION ALL   SELECT 'uniforme-new-york-knicks' AS Slug, 'img/baloncesto/knicks/knicks5.jpg' AS Ruta, 5 AS Orden
  UNION ALL   SELECT 'uniforme-seleccion-colombia' AS Slug, 'img/voliebol/colombia/colom1.jpg' AS Ruta, 1 AS Orden
  UNION ALL   SELECT 'uniforme-seleccion-colombia' AS Slug, 'img/voliebol/colombia/colom2.jpg' AS Ruta, 2 AS Orden
  UNION ALL   SELECT 'uniforme-seleccion-colombia' AS Slug, 'img/voliebol/colombia/colom3.jpg' AS Ruta, 3 AS Orden
  UNION ALL   SELECT 'uniforme-seleccion-colombia' AS Slug, 'img/voliebol/colombia/colom4.jpg' AS Ruta, 4 AS Orden
  UNION ALL   SELECT 'uniforme-seleccion-japonesa' AS Slug, 'img/voliebol/japon/japon1.jpg' AS Ruta, 1 AS Orden
  UNION ALL   SELECT 'uniforme-seleccion-japonesa' AS Slug, 'img/voliebol/japon/japon2.jpg' AS Ruta, 2 AS Orden
  UNION ALL   SELECT 'uniforme-seleccion-japonesa' AS Slug, 'img/voliebol/japon/japon3.jpg' AS Ruta, 3 AS Orden
  UNION ALL   SELECT 'uniforme-seleccion-japonesa' AS Slug, 'img/voliebol/japon/japon4.jpg' AS Ruta, 4 AS Orden
  UNION ALL   SELECT 'uniforme-seleccion-brasilena' AS Slug, 'img/voliebol/brasil/brasil1.jpg' AS Ruta, 1 AS Orden
  UNION ALL   SELECT 'uniforme-seleccion-brasilena' AS Slug, 'img/voliebol/brasil/brasil2.jpg' AS Ruta, 2 AS Orden
  UNION ALL   SELECT 'uniforme-seleccion-brasilena' AS Slug, 'img/voliebol/brasil/brasil3.jpg' AS Ruta, 3 AS Orden
  UNION ALL   SELECT 'uniforme-seleccion-brasilena' AS Slug, 'img/voliebol/brasil/brasil4.jpg' AS Ruta, 4 AS Orden
  UNION ALL   SELECT 'uniforme-escolar-colegio1' AS Slug, 'img/escolares/cole1/cole1.1.avif' AS Ruta, 1 AS Orden
  UNION ALL   SELECT 'uniforme-escolar-colegio1' AS Slug, 'img/escolares/cole1/cole1.2.avif' AS Ruta, 2 AS Orden
  UNION ALL   SELECT 'uniforme-escolar-colegio1' AS Slug, 'img/escolares/cole1/cole1.3.png' AS Ruta, 3 AS Orden
  UNION ALL   SELECT 'uniforme-escolar-colegio1' AS Slug, 'img/escolares/cole1/cole1.4.png' AS Ruta, 4 AS Orden
  UNION ALL   SELECT 'uniforme-escolar-colegio2' AS Slug, 'img/escolares/cole2/cole2.1.png' AS Ruta, 1 AS Orden
  UNION ALL   SELECT 'uniforme-escolar-colegio2' AS Slug, 'img/escolares/cole2/cole2.2.png' AS Ruta, 2 AS Orden
  UNION ALL   SELECT 'uniforme-escolar-colegio2' AS Slug, 'img/escolares/cole2/cole2.3.png' AS Ruta, 3 AS Orden
  UNION ALL   SELECT 'uniforme-escolar-colegio3' AS Slug, 'img/escolares/cole3/cole3.1.png' AS Ruta, 1 AS Orden
  UNION ALL   SELECT 'uniforme-escolar-colegio3' AS Slug, 'img/escolares/cole3/cole3.2.png' AS Ruta, 2 AS Orden
  UNION ALL   SELECT 'uniforme-escolar-colegio3' AS Slug, 'img/escolares/cole3/cole3.3.png' AS Ruta, 3 AS Orden
  UNION ALL   SELECT 'uniforme-escolar-colegio3' AS Slug, 'img/escolares/cole3/cole3.4.png' AS Ruta, 4 AS Orden
) v JOIN productos p ON p.Slug = v.Slug;
