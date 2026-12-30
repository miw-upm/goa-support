package es.upm.api.infrastructure.resources;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static es.upm.api.infrastructure.resources.DocumentAnalysisResource.DOCUMENT_ANALYSES;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class DocumentAnalysisResourceIT {
    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(authorities = "ROLE_operator")
    void previewWithoutStorageOrAws() throws Exception {
        var file = new MockMultipartFile("file", "scan.PDF", null, new byte[4_500_000]);
        mockMvc.perform(multipart(DOCUMENT_ANALYSES).file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Nota simple de prueba – 12345"))
                .andExpect(jsonPath("$.summary").isNotEmpty());
    }

    @Test
    @WithMockUser(authorities = "ROLE_operator")
    void rejectsInvalidFiles() throws Exception {
        mockMvc.perform(multipart(DOCUMENT_ANALYSES)).andExpect(status().isBadRequest());
        for (var file : new MockMultipartFile[]{
                new MockMultipartFile("file", "scan.pdf", null, new byte[0]),
                new MockMultipartFile("file", "scan.jpg", null, new byte[1]),
                new MockMultipartFile("file", "scan.pdf", null, new byte[4_500_001])}) {
            mockMvc.perform(multipart(DOCUMENT_ANALYSES).file(file)).andExpect(status().isBadRequest());
        }
    }

    @Test
    @WithMockUser(authorities = "ROLE_customer")
    void customerCannotAnalyze() throws Exception {
        var file = new MockMultipartFile("file", "scan.pdf", null, new byte[]{1});
        mockMvc.perform(multipart(DOCUMENT_ANALYSES).file(file)).andExpect(status().isUnauthorized());
    }
}
