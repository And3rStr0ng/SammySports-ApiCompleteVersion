/* SAMMY SPORTS - Exportar a CSV y PDF (sin librerías externas)
 *
 *  SammyExport.csv(nombreArchivo, filas)          filas = [[cabecera...], [dato...], ...]
 *  SammyExport.pdf({
 *      archivo: "inventario.pdf",
 *      titulo: "Inventario de insumos",
 *      subtitulo: "texto opcional bajo el título",
 *      horizontal: false,                          // true = hoja apaisada (tablas anchas)
 *      secciones: [
 *        { titulo: "Opcional", salto: false,       // salto:true = empieza en página nueva
 *          resumen: [["Total", "$ 10"], ...],      // pares etiqueta/valor (opcional)
 *          columnas: ["A", "B"], filas: [[...]],   // tabla (opcional)
 *          texto: "párrafo opcional" }
 *      ]
 *  })
 *
 * El PDF se arma a mano (Helvetica estándar, codificación WinAnsi): soporta tildes, ñ, ¿ ¡,
 * ajuste de línea dentro de las celdas, repetición de cabecera y numeración de páginas.
 * Todo lo que se exporta sale de los datos ya guardados, nunca de valores de ejemplo.
 */
(function (global) {
  'use strict';

  /* ======================= CSV ======================= */

  function descargar(nombre, blob) {
    var url = URL.createObjectURL(blob);
    var a = document.createElement('a');
    a.href = url;
    a.download = nombre;
    document.body.appendChild(a);
    a.click();
    a.remove();
    setTimeout(function () { URL.revokeObjectURL(url); }, 1500);
  }

  // Evita que Excel interprete celdas como fórmulas (=, +, -, @ al inicio de un texto)
  function celdaCSV(v) {
    var s = v == null ? '' : String(v);
    if (typeof v === 'string' && /^[=+\-@\t\r]/.test(s)) s = "'" + s;
    return '"' + s.replace(/"/g, '""') + '"';
  }

  function csv(nombre, filas) {
    var texto = filas.map(function (f) { return f.map(celdaCSV).join(','); }).join('\r\n');
    descargar(nombre, new Blob(['﻿' + texto], { type: 'text/csv;charset=utf-8;' }));
  }

  /* ======================= PDF ======================= */

  // Anchos de Helvetica / Helvetica-Bold (unidades por 1000) para ASCII 32..126
  var W_REG = [278,278,355,556,556,889,667,191,333,333,389,584,278,333,278,278,556,556,556,556,556,556,556,556,556,556,278,278,584,584,584,556,1015,667,667,722,722,667,611,778,722,278,500,667,556,833,722,778,667,778,722,667,611,722,667,944,667,667,611,278,278,278,469,556,333,556,556,500,556,556,278,556,556,222,222,500,222,833,556,556,556,556,333,500,278,556,500,722,500,500,500,334,260,334,584];
  var W_BOLD = [278,333,474,556,556,889,722,238,333,333,389,584,278,333,278,278,556,556,556,556,556,556,556,556,556,556,333,333,584,584,584,611,975,722,722,722,722,667,611,778,722,278,556,722,611,833,722,778,667,778,722,667,611,722,667,944,667,667,611,333,278,333,584,556,333,556,611,556,611,556,333,611,611,278,278,556,278,889,611,611,611,611,389,556,333,611,556,778,556,556,500,389,280,389,584];

  // Unicode -> byte WinAnsi (cp1252) para lo que realmente aparece en español
  var ESPECIALES = {
    '€':128,'‚':130,'ƒ':131,'„':132,'…':133,'†':134,'‡':135,'‰':137,'Š':138,'‹':139,'Œ':140,'Ž':142,
    '‘':145,'’':146,'“':147,'”':148,'•':149,'–':150,'—':151,'™':153,'š':154,'›':155,'œ':156,'ž':158,'Ÿ':159
  };

  function codificar(texto) {
    var bytes = [];
    var s = String(texto == null ? '' : texto).replace(/\s+/g, ' ');
    for (var i = 0; i < s.length; i++) {
      var ch = s[i], c = s.charCodeAt(i);
      if (c >= 32 && c <= 126) bytes.push(c);
      else if (c >= 160 && c <= 255) bytes.push(c);      // Latin-1: áéíóúñü¿¡·°...
      else if (ESPECIALES[ch]) bytes.push(ESPECIALES[ch]);
      else bytes.push(63);                                // '?'
    }
    return bytes;
  }

  function ancho(bytes, tam, negrita) {
    var t = negrita ? W_BOLD : W_REG, suma = 0;
    for (var i = 0; i < bytes.length; i++) {
      var b = bytes[i];
      suma += (b >= 32 && b <= 126) ? t[b - 32] : (b >= 192 ? 600 : 556);   // acentuadas ~ letra base
    }
    return suma * tam / 1000;
  }

  function hex(bytes) {
    var h = '';
    for (var i = 0; i < bytes.length; i++) h += (bytes[i] < 16 ? '0' : '') + bytes[i].toString(16);
    return '<' + h + '>';
  }

  function num(n) { return (Math.round(n * 100) / 100).toString(); }

  // Parte un texto en líneas que quepan en `max` puntos (corta palabras muy largas)
  function envolver(texto, max, tam, negrita) {
    var palabras = String(texto == null ? '' : texto).split(/\s+/).filter(Boolean);
    var lineas = [], actual = [];
    function w(b) { return ancho(b, tam, negrita); }
    palabras.forEach(function (p) {
      var pb = codificar(p);
      while (w(pb) > max && pb.length > 1) {                 // palabra más ancha que la celda
        var k = pb.length - 1;
        while (k > 1 && w(pb.slice(0, k)) > max) k--;
        if (actual.length) { lineas.push(actual); actual = []; }
        lineas.push(pb.slice(0, k));
        pb = pb.slice(k);
      }
      var prueba = actual.length ? actual.concat([32], pb) : pb;
      if (w(prueba) <= max || !actual.length) actual = prueba;
      else { lineas.push(actual); actual = pb; }
    });
    if (actual.length || !lineas.length) lineas.push(actual);
    return lineas;
  }

  var NUMERICO = /^[-+−]?\s*[$€]?\s*[-+−]?\s*[\d.,]+\s*(%|[a-zA-Z]{0,3})?$/;

  function construirPDF(op) {
    var horizontal = !!op.horizontal;
    var PW = horizontal ? 842 : 595, PH = horizontal ? 595 : 842;
    var M = 40, UTIL = PW - 2 * M, PIE = 28;
    var paginas = [], cs = null, y = 0;

    var AZUL = '0.043 0.114 0.227', NARANJA = '0.875 0.263 0', GRIS = '0.93 0.94 0.96', TEXTO = '0.08 0.13 0.22';

    function nuevaPagina() {
      cs = [];
      paginas.push(cs);
      y = PH - M;
      // Encabezado de marca en cada página
      txt(M, y - 10, 'SAMMY SPORTS', 11, true, NARANJA);
      linea(M, y - 16, PW - M, y - 16, '0.85 0.87 0.9');
      y -= 34;
    }
    function txt(x, yy, texto, tam, negrita, color, derecha, anchoCelda) {
      var b = Array.isArray(texto) ? texto : codificar(texto);
      var px = x;
      if (derecha) px = x + anchoCelda - ancho(b, tam, negrita);
      cs.push('BT /' + (negrita ? 'F2' : 'F1') + ' ' + tam + ' Tf ' + (color || TEXTO) + ' rg ' +
        num(px) + ' ' + num(yy) + ' Td ' + hex(b) + ' Tj ET');
    }
    function rect(x, yy, w, h, color) { cs.push(color + ' rg ' + num(x) + ' ' + num(yy) + ' ' + num(w) + ' ' + num(h) + ' re f'); }
    function linea(x1, y1, x2, y2, color) {
      cs.push(color + ' RG 0.5 w ' + num(x1) + ' ' + num(y1) + ' m ' + num(x2) + ' ' + num(y2) + ' l S');
    }
    function espacio(h) { if (y - h < M + PIE) nuevaPagina(); }

    nuevaPagina();

    // Título del documento
    txt(M, y, op.titulo || 'Reporte', 18, true, AZUL); y -= 20;
    var sub = (op.subtitulo ? op.subtitulo + '  ·  ' : '') + 'Generado el ' + new Date().toLocaleString('es-CO');
    txt(M, y, sub, 9, false, '0.4 0.45 0.55'); y -= 22;

    (op.secciones || []).forEach(function (sec) {
      if (sec.salto) { nuevaPagina(); }
      if (sec.titulo) {
        espacio(40);
        txt(M, y, sec.titulo, 12, true, AZUL); y -= 6;
        linea(M, y, M + UTIL, y, NARANJA); y -= 16;
      }
      if (sec.resumen && sec.resumen.length) {
        sec.resumen.forEach(function (par) {
          espacio(16);
          txt(M, y, par[0], 10, false, '0.35 0.4 0.5');
          txt(M + UTIL * 0.55, y, par[1], 10, true, TEXTO, true, UTIL * 0.45);
          y -= 15;
        });
        y -= 8;
      }
      if (sec.texto) {
        y -= 14;
        envolver(sec.texto, UTIL, 10, false).forEach(function (l) { espacio(14); txt(M, y, l, 10); y -= 14; });
        y -= 6;
      }
      if (sec.columnas && sec.filas) tabla(sec);
    });

    function tabla(sec) {
      var cols = sec.columnas, filas = sec.filas, n = cols.length, TAM = 8.5, PAD = 4, LH = 11;
      // Alineación: derecha si TODAS las celdas de la columna parecen números
      var der = cols.map(function (_, c) {
        return filas.length > 0 && filas.every(function (f) { var v = String(f[c] == null ? '' : f[c]).trim(); return v === '' || NUMERICO.test(v); });
      });
      // Ancho deseado por columna: lo que mide su contenido más largo (con tope), luego se reparte
      var deseado = cols.map(function (h, c) {
        var m = ancho(codificar(h), TAM, true);
        filas.forEach(function (f) { m = Math.max(m, Math.min(ancho(codificar(f[c]), TAM, false), 220)); });
        return m + 2 * PAD;
      });
      var total = deseado.reduce(function (a, b) { return a + b; }, 0);
      var anchos = total > UTIL
        ? deseado.map(function (d) { return Math.max(34, d * UTIL / total); })
        : deseado.map(function (d) { return d + (UTIL - total) / n; });
      var ajuste = anchos.reduce(function (a, b) { return a + b; }, 0);
      anchos = anchos.map(function (a) { return a * UTIL / ajuste; });

      function cabecera() {
        var lineas = cols.map(function (h, c) { return envolver(h, anchos[c] - 2 * PAD, TAM, true); });
        var alto = Math.max.apply(null, lineas.map(function (l) { return l.length; })) * LH + 2 * PAD - 2;
        espacio(alto + LH * 2);
        rect(M, y - alto, UTIL, alto, AZUL);
        var x = M;
        lineas.forEach(function (ls, c) {
          ls.forEach(function (l, i) { txt(x + PAD, y - PAD - 8 - i * LH + 1, l, TAM, true, '1 1 1', der[c], anchos[c] - 2 * PAD); });
          x += anchos[c];
        });
        y -= alto;
      }

      cabecera();
      if (!filas.length) { txt(M + PAD, y - 14, 'Sin registros.', 9, false, '0.4 0.45 0.55'); y -= 22; return; }

      filas.forEach(function (f, r) {
        var lineas = f.map(function (v, c) { return envolver(v, anchos[c] - 2 * PAD, TAM, false); });
        var alto = Math.max.apply(null, lineas.map(function (l) { return l.length; })) * LH + 2 * PAD - 2;
        if (y - alto < M + PIE) { nuevaPagina(); cabecera(); }
        if (r % 2 === 1) rect(M, y - alto, UTIL, alto, GRIS);
        var x = M;
        lineas.forEach(function (ls, c) {
          ls.forEach(function (l, i) { txt(x + PAD, y - PAD - 8 - i * LH + 1, l, TAM, false, TEXTO, der[c], anchos[c] - 2 * PAD); });
          x += anchos[c];
        });
        y -= alto;
        linea(M, y, M + UTIL, y, '0.88 0.9 0.93');
      });
      y -= 16;
    }

    // Pie con numeración (se escribe al final, ya sabiendo cuántas páginas hay)
    paginas.forEach(function (contenido, i) {
      cs = contenido;
      linea(M, M + 12, PW - M, M + 12, '0.85 0.87 0.9');
      txt(M, M, 'Sammy Sports · Documento generado desde el panel de administración', 8, false, '0.5 0.55 0.65');
      var p = 'Página ' + (i + 1) + ' de ' + paginas.length;
      txt(PW - M - ancho(codificar(p), 8, false), M, p, 8, false, '0.5 0.55 0.65');
    });

    // ---- Estructura del archivo PDF ----
    var objetos = [];                                        // cadenas ASCII (todo va en hexadecimal)
    var nPag = paginas.length;
    // 1 catálogo, 2 páginas, 3 F1, 4 F2, luego (página, contenido) por cada página
    objetos[1] = '<< /Type /Catalog /Pages 2 0 R >>';
    var kids = [];
    for (var i = 0; i < nPag; i++) kids.push((5 + i * 2) + ' 0 R');
    objetos[2] = '<< /Type /Pages /Kids [' + kids.join(' ') + '] /Count ' + nPag + ' >>';
    objetos[3] = '<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>';
    objetos[4] = '<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>';
    paginas.forEach(function (contenido, i) {
      var flujo = contenido.join('\n');
      objetos[5 + i * 2] = '<< /Type /Page /Parent 2 0 R /MediaBox [0 0 ' + PW + ' ' + PH + '] ' +
        '/Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> /Contents ' + (6 + i * 2) + ' 0 R >>';
      objetos[6 + i * 2] = '<< /Length ' + flujo.length + ' >>\nstream\n' + flujo + '\nendstream';
    });

    var salida = '%PDF-1.4\n', offsets = [];
    for (var k = 1; k < objetos.length; k++) {
      offsets[k] = salida.length;
      salida += k + ' 0 obj\n' + objetos[k] + '\nendobj\n';
    }
    var xref = salida.length;
    salida += 'xref\n0 ' + objetos.length + '\n0000000000 65535 f \n';
    for (var j = 1; j < objetos.length; j++) salida += ('0000000000' + offsets[j]).slice(-10) + ' 00000 n \n';
    salida += 'trailer\n<< /Size ' + objetos.length + ' /Root 1 0 R /Info << /Title ' + hex(codificar(op.titulo || 'Reporte')) +
      ' /Producer (Sammy Sports) >> >>\nstartxref\n' + xref + '\n%%EOF';

    var u8 = new Uint8Array(salida.length);                  // todo es ASCII: 1 carácter = 1 byte
    for (var q = 0; q < salida.length; q++) u8[q] = salida.charCodeAt(q) & 255;
    return u8;
  }

  function pdf(op) {
    descargar(op.archivo || 'documento.pdf', new Blob([construirPDF(op)], { type: 'application/pdf' }));
  }

  /* ======================= Utilidades comunes ======================= */

  var COP = typeof Intl !== 'undefined' ? new Intl.NumberFormat('es-CO', { maximumFractionDigits: 2 }) : null;
  function dinero(n) { return '$' + (COP ? COP.format(Number(n) || 0) : String(n)); }
  function fechaArchivo() {
    var d = new Date();
    return d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0');
  }

  // Secciones de un comprobante de nómina (las usan Personal -PDF por lote- y Nómina)
  function seccionesComprobante(c, salto) {
    var secs = [{
      titulo: c.nombre + ' (' + c.id + ')',
      salto: !!salto,
      resumen: [['Cargo / operación', c.cargo || '-'], ['Documento', c.documento || '-']],
      columnas: ['Producto / operación', 'Cantidad', 'Tarifa unitaria', 'Subtotal'],
      filas: (c.productos || []).map(function (p) {
        return [p.nombre, String(p.cantidad), dinero(p.tarifa), dinero(p.subtotal)];
      })
    }];
    secs.push({
      titulo: 'Deducciones y adelantos',
      columnas: ['Concepto', 'Monto'],
      filas: (c.deducciones || []).map(function (d) { return [d.nombre, '-' + dinero(d.monto)]; })
    });
    secs.push({
      titulo: 'Resumen de pago',
      resumen: [
        ['Total ingresos', dinero(c.totalIngresos)],
        ['Total deducciones', '-' + dinero(c.totalDeducciones)],
        ['NETO A PAGAR', dinero(c.neto)]
      ],
      texto: 'Firma del empleado (recibí conforme): ______________________________'
    });
    return secs;
  }

  var API = { seccionesComprobante: seccionesComprobante, csv: csv, pdf: pdf, construirPDF: construirPDF, dinero: dinero, fechaArchivo: fechaArchivo };
  if (typeof module !== 'undefined' && module.exports) module.exports = API;
  global.SammyExport = API;
})(typeof window !== 'undefined' ? window : globalThis);
