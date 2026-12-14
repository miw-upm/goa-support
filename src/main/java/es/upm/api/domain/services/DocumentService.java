package es.upm.api.domain.services;

import es.upm.miw.exception.BadGatewayException;
import es.upm.miw.exception.BadRequestException;
import es.upm.miw.exception.ConflictException;
import es.upm.miw.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

import static java.util.Map.entry;

@Service
@RequiredArgsConstructor
public class DocumentService {
    private static final String SEGMENT = "(?!\\.{1,2}/)[^/\\\\\\p{Cntrl}]+";
    private static final Pattern FILE_REFERENCE = Pattern.compile("(?:" + SEGMENT + "/)*" + SEGMENT + "\\.[a-zA-Z0-9]+");
    private static final Map<String, String> CONTENT_TYPES = Map.ofEntries(
            entry("pdf", "application/pdf"),
            entry("doc", "application/msword"),
            entry("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
            entry("xls", "application/vnd.ms-excel"),
            entry("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
            entry("csv", "text/csv"),
            entry("ppt", "application/vnd.ms-powerpoint"),
            entry("pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation"),
            entry("odt", "application/vnd.oasis.opendocument.text"),
            entry("ods", "application/vnd.oasis.opendocument.spreadsheet"),
            entry("odp", "application/vnd.oasis.opendocument.presentation"),
            entry("txt", "text/plain"), entry("rtf", "application/rtf"), entry("md", "text/markdown"),
            entry("jpg", "image/jpeg"), entry("jpeg", "image/jpeg"), entry("png", "image/png"),
            entry("webp", "image/webp"), entry("tif", "image/tiff"), entry("tiff", "image/tiff"),
            entry("heic", "image/heic"), entry("eml", "message/rfc822"), entry("msg", "application/vnd.ms-outlook")
    );

    private final @Nullable S3Client s3;

    @Value("${app.s3.bucket:}")
    private String bucket;

    public String upload(String fileReference, MultipartFile file) {
        String contentType = validateReference(fileReference);
        String filename = file.getOriginalFilename();
        if (filename != null && !filename.isEmpty() && !filename.toLowerCase(Locale.ROOT).endsWith("." + extension(fileReference))) {
            throw new BadRequestException("La extensión del archivo no coincide con la referencia.");
        }
        try (var stream = new BufferedInputStream(file.getInputStream())) {
            if (s3 != null) {
                s3.putObject(request -> request.bucket(bucket).key(fileReference)
                                .contentType(contentType).ifNoneMatch("*"),
                        RequestBody.fromInputStream(stream, file.getSize()));
            }
            return fileReference;
        } catch (S3Exception e) {
            if (e.statusCode() == 412) throw new ConflictException("El documento ya existe.");
            throw new BadGatewayException("No se pudo guardar el documento.", e);
        } catch (SdkException | IOException e) {
            throw new BadGatewayException("No se pudo guardar el documento.", e);
        }
    }

    public record Content(Resource resource, String contentType) {
    }

    public Optional<Content> read(String fileReference) {
        String contentType = validateReference(fileReference);
        if (s3 == null) return Optional.empty();
        try {
            var stream = s3.getObject(request -> request.bucket(bucket).key(fileReference));
            return Optional.of(new Content(new InputStreamResource(stream), contentType));
        } catch (S3Exception e) {
            if (e.statusCode() == 404) throw new NotFoundException("Documento no encontrado.");
            throw new BadGatewayException("No se pudo leer el documento.", e);
        } catch (SdkException e) {
            throw new BadGatewayException("No se pudo leer el documento.", e);
        }
    }

    public void delete(String fileReference) {
        validateReference(fileReference);
        if (s3 == null) return;
        try {
            s3.deleteObject(request -> request.bucket(bucket).key(fileReference));
        } catch (SdkException e) {
            throw new BadGatewayException("No se pudo borrar el documento.", e);
        }
    }

    private static String validateReference(String reference) {
        if (reference.getBytes(StandardCharsets.UTF_8).length > 1024 || !FILE_REFERENCE.matcher(reference).matches()) {
            throw new BadRequestException("Referencia de documento incorrecta.");
        }
        String type = CONTENT_TYPES.get(extension(reference));
        if (type == null) {
            throw new BadRequestException("Extensión de documento no permitida.");
        }
        return type;
    }

    private static String extension(String reference) {
        return reference.substring(reference.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    }
}
