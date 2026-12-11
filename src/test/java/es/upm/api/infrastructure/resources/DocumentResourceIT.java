package es.upm.api.infrastructure.resources;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;

import static es.upm.api.infrastructure.resources.DocumentResource.DOCUMENTS;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class DocumentResourceIT {
    private static final String REFERENCE = "billings/2026/factura-A-0042.pdf";

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(authorities = "ROLE_operator")
    void employeeCanRegisterAndReadButCannotDelete() throws Exception {
        var file = new MockMultipartFile("file", "scan.pdf", "application/pdf", "%PDF-1.7".getBytes(StandardCharsets.US_ASCII));
        mockMvc.perform(multipart(DOCUMENTS).file(file).param("fileReference", REFERENCE))
                .andExpect(status().isOk()).andExpect(content().string(REFERENCE));
        mockMvc.perform(get(DOCUMENTS).param("fileReference", REFERENCE)).andExpect(status().isNoContent());
        mockMvc.perform(delete(DOCUMENTS).param("fileReference", REFERENCE)).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(authorities = "ROLE_admin")
    void adminCanDelete() throws Exception {
        mockMvc.perform(delete(DOCUMENTS).param("fileReference", REFERENCE)).andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(authorities = "ROLE_customer")
    void customerCannotRead() throws Exception {
        mockMvc.perform(get(DOCUMENTS).param("fileReference", REFERENCE)).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(authorities = "ROLE_url_token")
    void accessLinkCannotRead() throws Exception {
        mockMvc.perform(get(DOCUMENTS).param("fileReference", REFERENCE)).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(authorities = "ROLE_lawyer")
    void rejectsNonPdfFilesEvenInSimulation() throws Exception {
        var file = new MockMultipartFile("file", "scan.pdf", "application/pdf", new byte[]{1, 2, 3});
        mockMvc.perform(multipart(DOCUMENTS).file(file).param("fileReference", REFERENCE))
                .andExpect(status().isBadRequest());
    }
}
