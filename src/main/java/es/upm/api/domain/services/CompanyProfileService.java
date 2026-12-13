package es.upm.api.domain.services;

import es.upm.api.domain.model.CompanyProfile;
import es.upm.miw.exception.BadGatewayException;
import es.upm.miw.exception.NotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.util.Optional;

@Service
public class CompanyProfileService {
    private final CompanyProfile profile;
    private final Optional<S3Client> s3;
    private final String bucket;

    public CompanyProfileService(CompanyProfile profile, Optional<S3Client> s3, @Value("${app.s3.bucket:}") String bucket) {
        this.profile = profile;
        this.s3 = s3;
        this.bucket = bucket;
    }

    public CompanyProfile read() {
        return this.profile;
    }

    public Resource logo() {
        return image("company-profile/logo.png");
    }

    public Resource stamp() {
        return image("company-profile/stamp.png");
    }

    private Resource image(String key) {
        if (s3.isEmpty()) {
            return new ClassPathResource(key);
        }
        try {
            GetObjectRequest request = GetObjectRequest.builder().bucket(bucket).key(key).build();
            return new InputStreamResource(s3.get().getObject(request));
        } catch (SdkException e) {
            if (e instanceof S3Exception error && error.statusCode() == 404) {
                throw new NotFoundException("Imagen de empresa no encontrada.");
            }
            throw new BadGatewayException("No se pudo leer la imagen de empresa.", e);
        }
    }
}
