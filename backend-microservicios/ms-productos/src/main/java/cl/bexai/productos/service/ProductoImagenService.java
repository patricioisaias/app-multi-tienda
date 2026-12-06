package cl.bexai.productos.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

/**
 * Almacenamiento seguro en disco para fotografías 1:1 de productos en ms-productos.
 */
@Service
public class ProductoImagenService {

    public static final String PREFIJO_URL = "/api/productos/imagenes/";
    private static final long MAX_BYTES = 5L * 1024L * 1024L;
    private static final Set<String> EXTENSIONES_PERMITIDAS = Set.of(".jpg", ".jpeg", ".png", ".webp");

    private final Path directorioBase;

    public ProductoImagenService(@Value("${app.uploads.dir:./uploads/productos}") String uploadsDir) {
        this.directorioBase = Paths.get(uploadsDir).toAbsolutePath().normalize();
    }

    public String guardarImagen(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Debe seleccionar una imagen válida.");
        }
        if (archivo.getSize() > MAX_BYTES) {
            throw new ResponseStatusException(HttpStatus.CONTENT_TOO_LARGE, "La imagen excede el tamaño máximo de 5 MB.");
        }

        String extension = resolverExtension(archivo.getContentType(), archivo.getOriginalFilename());
        if (!EXTENSIONES_PERMITIDAS.contains(extension)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Formato de imagen no soportado. Usa JPG, PNG o WEBP."
            );
        }

        try {
            Files.createDirectories(directorioBase);
            String nombreSeguro = "prod_" + UUID.randomUUID().toString().replace("-", "") + extension;
            Path destino = directorioBase.resolve(nombreSeguro).normalize();
            if (!destino.startsWith(directorioBase)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ruta de archivo no permitida.");
            }
            try (InputStream in = archivo.getInputStream()) {
                Files.copy(in, destino, StandardCopyOption.REPLACE_EXISTING);
            }
            return nombreSeguro;
        } catch (IOException e) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "No se pudo almacenar la imagen del producto."
            );
        }
    }

    public Resource cargarImagen(String nombreArchivo) {
        Path ruta = resolverRutaSegura(nombreArchivo);
        if (!Files.exists(ruta) || !Files.isRegularFile(ruta)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Fotografía no encontrada.");
        }
        try {
            return new UrlResource(ruta.toUri());
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error al leer la fotografía.");
        }
    }

    public MediaType resolverMediaType(String nombreArchivo) {
        String lower = nombreArchivo == null ? "" : nombreArchivo.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".png")) {
            return MediaType.IMAGE_PNG;
        }
        if (lower.endsWith(".webp")) {
            return MediaType.parseMediaType("image/webp");
        }
        return MediaType.IMAGE_JPEG;
    }

    public void eliminarImagenSiLocal(String imagenUrl) {
        if (imagenUrl == null || !imagenUrl.startsWith(PREFIJO_URL)) {
            return;
        }
        String nombre = imagenUrl.substring(PREFIJO_URL.length()).trim();
        if (nombre.isEmpty() || nombre.contains("/") || nombre.contains("\\") || nombre.contains("..")) {
            return;
        }
        try {
            Path ruta = directorioBase.resolve(nombre).normalize();
            if (ruta.startsWith(directorioBase)) {
                Files.deleteIfExists(ruta);
            }
        } catch (IOException ignored) {
            // Limpieza tolerante a fallos
        }
    }

    private Path resolverRutaSegura(String nombreArchivo) {
        if (nombreArchivo == null || nombreArchivo.isBlank()
                || nombreArchivo.contains("..")
                || nombreArchivo.contains("/")
                || nombreArchivo.contains("\\")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nombre de archivo inválido.");
        }
        Path ruta = directorioBase.resolve(nombreArchivo).normalize();
        if (!ruta.startsWith(directorioBase)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ruta de archivo inválida.");
        }
        return ruta;
    }

    private String resolverExtension(String contentType, String originalFilename) {
        String ct = contentType == null ? "" : contentType.toLowerCase(Locale.ROOT);
        if (ct.contains("png")) {
            return ".png";
        }
        if (ct.contains("webp")) {
            return ".webp";
        }
        if (ct.contains("jpeg") || ct.contains("jpg")) {
            return ".jpg";
        }
        if (originalFilename != null) {
            int punto = originalFilename.lastIndexOf('.');
            if (punto >= 0) {
                return originalFilename.substring(punto).toLowerCase(Locale.ROOT);
            }
        }
        return ".jpg";
    }
}
