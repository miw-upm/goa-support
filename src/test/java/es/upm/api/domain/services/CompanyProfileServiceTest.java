package es.upm.api.domain.services;

import es.upm.api.domain.model.CompanyProfile;
import es.upm.miw.exception.BadGatewayException;
import es.upm.miw.exception.NotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.util.ReflectionTestUtils;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.ByteArrayInputStream;
import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CompanyProfileServiceTest {
    private final S3Client s3 = mock(S3Client.class);
    private final CompanyProfileService service = new CompanyProfileService(new CompanyProfile(), s3);

    CompanyProfileServiceTest() {
        ReflectionTestUtils.setField(service, "bucket", "test-bucket");
    }

    @Test
    void usesLocalImagesWithoutS3() {
        try (var context = new AnnotationConfigApplicationContext(CompanyProfile.class, CompanyProfileService.class)) {
            var local = context.getBean(CompanyProfileService.class);
            assertThat(local.logo()).isEqualTo(new ClassPathResource("company-profile/logo.png"));
            assertThat(local.stamp()).isEqualTo(new ClassPathResource("company-profile/stamp.png"));
            assertThat(local.logo().isReadable()).isTrue();
            assertThat(local.stamp().isReadable()).isTrue();
        }
    }

    @Test
    void readsEachImageFromItsOwnKey() throws IOException {
        when(s3.getObject(request("logo"))).thenReturn(response(new byte[]{1, 2}));
        when(s3.getObject(request("stamp"))).thenReturn(response(new byte[]{3, 4}));

        try (var logo = service.logo().getInputStream(); var stamp = service.stamp().getInputStream()) {
            assertThat(logo.readAllBytes()).containsExactly(1, 2);
            assertThat(stamp.readAllBytes()).containsExactly(3, 4);
        }
    }

    @Test
    void doesNotSubstituteLocalImagesWhenS3Fails() {
        when(s3.getObject(request("logo"))).thenThrow(S3Exception.builder().statusCode(404).build());
        when(s3.getObject(request("stamp"))).thenThrow(S3Exception.builder().statusCode(403).build());
        assertThatThrownBy(service::logo).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(service::stamp).isInstanceOf(BadGatewayException.class);
    }

    private GetObjectRequest request(String name) {
        return GetObjectRequest.builder().bucket("test-bucket").key("company-profile/" + name + ".png").build();
    }

    private ResponseInputStream<GetObjectResponse> response(byte[] bytes) {
        return new ResponseInputStream<>(GetObjectResponse.builder().build(), new ByteArrayInputStream(bytes));
    }
}
