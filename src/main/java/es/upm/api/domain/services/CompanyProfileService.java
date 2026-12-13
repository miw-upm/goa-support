package es.upm.api.domain.services;

import es.upm.api.domain.model.CompanyProfile;
import es.upm.miw.exception.BadGatewayException;
import es.upm.miw.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

@Service
@RequiredArgsConstructor
public class CompanyProfileService {
    private static final String IMAGE_PATH = "company-profile/";

    private final CompanyProfile profile;
    private final @Nullable S3Client s3;

    @Value("${app.s3.bucket:}")
    private String bucket;

    public CompanyProfile read() {
        return this.profile;
    }

    public Resource logo() {
        return image("logo.png");
    }

    public Resource stamp() {
        return image("stamp.png");
    }

    private Resource image(String filename) {
        String key = IMAGE_PATH + filename;
        if (s3 == null) {
            return new ClassPathResource(key);
        }
        try {
            GetObjectRequest request = GetObjectRequest.builder().bucket(bucket).key(key).build();
            return new InputStreamResource(s3.getObject(request));
        } catch (SdkException e) {
            if (e instanceof S3Exception error && error.statusCode() == 404) {
                throw new NotFoundException("Imagen de empresa no encontrada.");
            }
            throw new BadGatewayException("No se pudo leer la imagen de empresa.", e);
        }
    }
}
