package es.upm.api.infrastructure.resources;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static es.upm.api.infrastructure.resources.ExpenseAnalysisResource.EXPENSE_ANALYSES;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class ExpenseAnalysisResourceIT {
    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(authorities = "ROLE_operator")
    void previewWithoutStorageOrAws() throws Exception {
        for (String extension : new String[]{"PDF", "jpg", "jpeg", "png"}) {
            var file = new MockMultipartFile("file", "scan." + extension, null, new byte[]{1});
            mockMvc.perform(multipart(EXPENSE_ANALYSES).file(file))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.invoiceNumber").value("TEST-001"))
                    .andExpect(jsonPath("$.expenses[0].vatRate").value(21))
                    .andExpect(jsonPath("$.expenses[0].taxCategory").value("SUMINISTROS"))
                    .andExpect(jsonPath("$.balanced").value(true))
                    .andExpect(jsonPath("$.warnings[0]").exists());
        }
    }

    @Test
    @WithMockUser(authorities = "ROLE_operator")
    void rejectsInvalidFiles() throws Exception {
        mockMvc.perform(multipart(EXPENSE_ANALYSES)).andExpect(status().isBadRequest());
        for (var file : new MockMultipartFile[]{
                new MockMultipartFile("file", "scan.pdf", null, new byte[0]),
                new MockMultipartFile("file", "scan.exe", null, new byte[1]),
                new MockMultipartFile("file", "scan.pdf", null, new byte[4_500_001])}) {
            mockMvc.perform(multipart(EXPENSE_ANALYSES).file(file)).andExpect(status().isBadRequest());
        }
    }

    @Test
    @WithMockUser(authorities = "ROLE_customer")
    void customerCannotAnalyze() throws Exception {
        var file = new MockMultipartFile("file", "scan.pdf", null, new byte[]{1});
        mockMvc.perform(multipart(EXPENSE_ANALYSES).file(file)).andExpect(status().isUnauthorized());
    }
}
