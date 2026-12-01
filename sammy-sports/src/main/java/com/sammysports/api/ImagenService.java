package com.sammysports.api;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Guarda las fotos que sube el admin en una carpeta del disco (sammy.uploads.dir) y
 * devuelve la ruta relativa que se guarda en productoimagen.Ruta (uploads/catalogo/xxx.png).
 * No confia en el nombre ni en el tipo que manda el navegador: mira los primeros bytes.
 */
@Service
public class ImagenService {

    static final long MAX_BYTES = 5L * 1024 * 1024;

    private final Path carpeta;

    public ImagenService(@Value("${sammy.uploads.dir:uploads}") String dir) {
        this.carpeta = Paths.get(dir).toAbsolutePath().normalize();
    }

    public Path raiz() {
        return carpeta;
    }

    public String guardar(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw ApiException.invalido("Selecciona una imagen.", "archivo");
        }
        if (archivo.getSize() > MAX_BYTES) {
            throw ApiException.invalido("La imagen pesa más de 5 MB.", "archivo");
        }
        try {
            byte[] cab = new byte[16];
            int n;
            try (InputStream in = archivo.getInputStream()) {
                n = in.readNBytes(cab, 0, cab.length);
            }
            String ext = extension(cab, n);
            if (ext == null) {
                throw ApiException.invalido("Solo se aceptan imágenes JPG, PNG, WEBP o AVIF.", "archivo");
            }
            Path destinoDir = carpeta.resolve("catalogo");
            Files.createDirectories(destinoDir);
            String nombre = UUID.randomUUID().toString().replace("-", "") + "." + ext;
            try (InputStream in = archivo.getInputStream()) {
                Files.copy(in, destinoDir.resolve(nombre), StandardCopyOption.REPLACE_EXISTING);
            }
            return "uploads/catalogo/" + nombre;
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo guardar la imagen.", "UPLOAD_FAILED",
                    null);
        }
    }

    private static String extension(byte[] b, int n) {
        if (n >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (n >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') {
            return "png";
        }
        if (n >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return "webp";
        }
        if (n >= 12 && b[4] == 'f' && b[5] == 't' && b[6] == 'y' && b[7] == 'p'
                && b[8] == 'a' && b[9] == 'v' && b[10] == 'i' && b[11] == 'f') {
            return "avif";
        }
        return null;
    }
}
