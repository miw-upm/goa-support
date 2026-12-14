package es.upm.api.domain.services;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class DocumentServiceTest {
    @Test
    void acceptsDocumentsWithoutStorageWhenS3IsAbsent() {
        try (var context = new AnnotationConfigApplicationContext(DocumentService.class)) {
            var service = context.getBean(DocumentService.class);
            var file = new MockMultipartFile("file", "%PDF-1.7 test".getBytes(StandardCharsets.US_ASCII));
            String reference = service.upload("test.pdf", file);
            assertThat(reference).isEqualTo("test.pdf");
            assertThat(service.read(reference)).isEmpty();
            service.delete(reference);
        }
    }

    @ParameterizedTest
    @CsvSource({"pdf,application/pdf", "XLSX,application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "docx,application/vnd.openxmlformats-officedocument.wordprocessingml.document", "jpg,image/jpeg"})
    void uploadsOriginalBytesReadsAndDeletesUsingTheSameReference(String extension, String type) throws Exception {
        var s3 = mock(S3Client.class);
        var service = new DocumentService(s3);
        ReflectionTestUtils.setField(service, "bucket", "test-bucket");
        String key = "nota_simple_refCatastral." + extension;
        byte[] file = "%PDF-1.7 test".getBytes(StandardCharsets.US_ASCII);
        when(s3.putObject(org.mockito.ArgumentMatchers.<Consumer<PutObjectRequest.Builder>>any(), any(RequestBody.class)))
                .thenAnswer(invocation -> {
                    var builder = PutObjectRequest.builder();
                    invocation.<Consumer<PutObjectRequest.Builder>>getArgument(0).accept(builder);
                    assertThat(builder.build().key()).isEqualTo(key);
                    assertThat(builder.build().bucket()).isEqualTo("test-bucket");
                    assertThat(builder.build().contentType()).isEqualTo(type);
                    var body = invocation.<RequestBody>getArgument(1);
                    assertThat(body.contentStreamProvider().newStream().readAllBytes()).isEqualTo(file);
                    return PutObjectResponse.builder().build();
                });
        String reference = service.upload(key, new MockMultipartFile("file", file));
        assertThat(reference).isEqualTo(key);
        verify(s3).putObject(org.mockito.ArgumentMatchers.<Consumer<PutObjectRequest.Builder>>any(), any(RequestBody.class));

        when(s3.getObject(org.mockito.ArgumentMatchers.<Consumer<GetObjectRequest.Builder>>any()))
                .thenAnswer(invocation -> {
                    var builder = GetObjectRequest.builder();
                    invocation.<Consumer<GetObjectRequest.Builder>>getArgument(0).accept(builder);
                    assertThat(builder.build().key()).isEqualTo(key);
                    assertThat(builder.build().bucket()).isEqualTo("test-bucket");
                    return new ResponseInputStream<>(GetObjectResponse.builder().build(), new ByteArrayInputStream(file));
                });
        var content = service.read(reference).orElseThrow();
        assertThat(content.contentType()).isEqualTo(type);
        try (var stream = content.resource().getInputStream()) {
            assertThat(stream.readAllBytes()).isEqualTo(file);
        }

        service.delete(reference);
        verify(s3).deleteObject(org.mockito.ArgumentMatchers.<Consumer<DeleteObjectRequest.Builder>>argThat(configure -> {
            var builder = DeleteObjectRequest.builder();
            configure.accept(builder);
            return builder.build().key().equals(key) && builder.build().bucket().equals("test-bucket");
        }));
    }
}
