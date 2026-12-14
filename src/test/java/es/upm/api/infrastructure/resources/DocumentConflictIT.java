package es.upm.api.infrastructure.resources;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.function.Consumer;

import static es.upm.api.infrastructure.resources.DocumentResource.DOCUMENTS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class DocumentConflictIT {
    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private S3Client s3;

    @ParameterizedTest
    @CsvSource({"pdf,application/pdf", "xlsx,application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "docx,application/vnd.openxmlformats-officedocument.wordprocessingml.document", "png,image/png"})
    @WithMockUser(authorities = "ROLE_operator")
    void duplicateUploadReturnsConflictAndKeepsOriginal(String extension, String type) throws Exception {
        String reference = "clients/marta/notas/nota_simple_refCatastral." + extension;
        var objects = new HashMap<String, byte[]>();
        when(s3.putObject(org.mockito.ArgumentMatchers.<Consumer<PutObjectRequest.Builder>>any(), any(RequestBody.class)))
                .thenAnswer(invocation -> {
                    var builder = PutObjectRequest.builder();
                    invocation.<Consumer<PutObjectRequest.Builder>>getArgument(0).accept(builder);
                    var request = builder.build();
                    assertThat(request.ifNoneMatch()).isEqualTo("*");
                    try (var stream = invocation.<RequestBody>getArgument(1).contentStreamProvider().newStream()) {
                        if (objects.putIfAbsent(request.key(), stream.readAllBytes()) != null) {
                            throw S3Exception.builder().statusCode(412).message("Precondition Failed").build();
                        }
                    }
                    return PutObjectResponse.builder().build();
                });
        when(s3.getObject(org.mockito.ArgumentMatchers.<Consumer<GetObjectRequest.Builder>>any())).thenAnswer(invocation -> {
            var builder = GetObjectRequest.builder();
            invocation.<Consumer<GetObjectRequest.Builder>>getArgument(0).accept(builder);
            byte[] bytes = objects.get(builder.build().key());
            return new ResponseInputStream<>(GetObjectResponse.builder().build(), new ByteArrayInputStream(bytes));
        });

        var original = new MockMultipartFile("file", "%PDF-1.7 original".getBytes(StandardCharsets.US_ASCII));
        var replacement = new MockMultipartFile("file", "%PDF-1.7 replacement".getBytes(StandardCharsets.US_ASCII));
        mockMvc.perform(multipart(DOCUMENTS).file(original).param("fileReference", reference))
                .andExpect(status().isOk()).andExpect(content().string(reference));
        mockMvc.perform(multipart(DOCUMENTS).file(replacement).param("fileReference", reference))
                .andExpect(status().isConflict());
        mockMvc.perform(get(DOCUMENTS).param("fileReference", reference))
                .andExpect(status().isOk()).andExpect(content().contentType(type)).andExpect(content().bytes(original.getBytes()));
    }
}
