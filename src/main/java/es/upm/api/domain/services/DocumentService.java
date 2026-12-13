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
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Optional;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class DocumentService {
    private static final String SEGMENT = "(?!\\.{1,2}/)[^/\\\\\\p{Cntrl}]+";
    private static final Pattern FILE_REFERENCE = Pattern.compile("(?:" + SEGMENT + "/)*" + SEGMENT + "\\.pdf", Pattern.CASE_INSENSITIVE);
    private static final byte[] PDF_HEADER = "%PDF-".getBytes(StandardCharsets.US_ASCII);

    private final @Nullable S3Client s3;

    @Value("${app.s3.bucket:}")
    private String bucket;

    public String upload(String fileReference, MultipartFile file) {
        validateReference(fileReference);
        try (var stream = new BufferedInputStream(file.getInputStream())) {
            stream.mark(PDF_HEADER.length);
            if (!Arrays.equals(stream.readNBytes(PDF_HEADER.length), PDF_HEADER)) {
                throw new BadRequestException("Seleccione un fichero PDF.");
            }
            if (s3 != null) {
                stream.reset();
                s3.putObject(request -> request.bucket(bucket).key(fileReference)
                                .contentType(MediaType.APPLICATION_PDF_VALUE).ifNoneMatch("*"),
                        RequestBody.fromInputStream(stream, file.getSize()));
            }
            return fileReference;
        } catch (S3Exception e) {
            if (e.statusCode() == 412) throw new ConflictException("El documento ya existe.");
            throw new BadGatewayException("No se pudo guardar el PDF.", e);
        } catch (SdkException | IOException e) {
            throw new BadGatewayException("No se pudo guardar el PDF.", e);
        }
    }

    public Optional<Resource> read(String fileReference) {
        validateReference(fileReference);
        if (s3 == null) return Optional.empty();
        try {
            return Optional.of(new InputStreamResource(s3.getObject(request -> request.bucket(bucket).key(fileReference))));
        } catch (S3Exception e) {
            if (e.statusCode() == 404) throw new NotFoundException("Documento no encontrado.");
            throw new BadGatewayException("No se pudo leer el PDF.", e);
        } catch (SdkException e) {
            throw new BadGatewayException("No se pudo leer el PDF.", e);
        }
    }

    public void delete(String fileReference) {
        validateReference(fileReference);
        if (s3 == null) return;
        try {
            s3.deleteObject(request -> request.bucket(bucket).key(fileReference));
        } catch (SdkException e) {
            throw new BadGatewayException("No se pudo borrar el PDF.", e);
        }
    }

    private void validateReference(String reference) {
        if (reference.getBytes(StandardCharsets.UTF_8).length > 1024 || !FILE_REFERENCE.matcher(reference).matches()) {
            throw new BadRequestException("Referencia de documento incorrecta.");
        }
    }
}
