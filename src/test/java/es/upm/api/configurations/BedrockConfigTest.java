package es.upm.api.configurations;

import es.upm.api.domain.services.DocumentAnalysisService;
import es.upm.api.domain.services.ExpenseAnalysisService;
import es.upm.miw.exception.BadGatewayException;
import org.junit.jupiter.api.Test;
import org.springframework.ai.bedrock.converse.BedrockChatOptions;
import org.springframework.ai.bedrock.converse.BedrockProxyChatModel;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mock.web.MockMultipartFile;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeAsyncClient;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeClient;
import software.amazon.awssdk.services.bedrockruntime.model.*;

import java.io.IOException;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BedrockConfigTest {
    private static final String MODEL = "eu.amazon.nova-2-lite-v1:0";
    private final MockMultipartFile file = new MockMultipartFile("file", "private.pdf", null, new byte[]{1, 2});
    private final BedrockRuntimeClient client = mock(BedrockRuntimeClient.class);

    private BedrockProxyChatModel model(String json) {
        var model = BedrockProxyChatModel.builder()
                .bedrockRuntimeClient(client)
                .bedrockRuntimeAsyncClient(mock(BedrockRuntimeAsyncClient.class))
                .options(BedrockChatOptions.builder().model(MODEL).temperature(0.0).build()).build();
        var message = Message.builder().role(ConversationRole.ASSISTANT).content(ContentBlock.fromText(json)).build();
        when(client.converse(any(ConverseRequest.class))).thenReturn(ConverseResponse.builder()
                .output(ConverseOutput.fromMessage(message)).stopReason(StopReason.END_TURN)
                .usage(u -> u.inputTokens(10).outputTokens(20).totalTokens(30)).build());
        return model;
    }

    private DocumentAnalysisService documentService(String json) throws IOException {
        return new DocumentAnalysisService(new BedrockConfig().documentAnalyzer(model(json),
                new ClassPathResource("prompts/document-analysis.md")));
    }

    @Test
    void documentPreviewPreservesLinesAndUsesNeutralFileName() throws IOException {
        var analysis = documentService("""
                {"title":"Nota simple","summary":"Finca: 0012\\nRegistro: Madrid"}
                """).analyze(file);
        assertEquals("Nota simple", analysis.title());
        assertEquals("Finca: 0012\nRegistro: Madrid", analysis.summary());
        verify(client).converse(argThat((ConverseRequest request) -> MODEL.equals(request.modelId())
                && request.messages().getFirst().content().stream().anyMatch(c -> c.document() != null
                && c.document().format() == DocumentFormat.PDF && c.document().name().equals("Documento"))));
    }

    @Test
    void rejectsIncompleteDocumentPreview() throws IOException {
        var service = documentService("{\"title\":\"Nota simple\",\"summary\":\" \"}");
        assertThrows(BadGatewayException.class, () -> service.analyze(file));
    }

    private ExpenseAnalysisService service(String json) throws IOException {
        return new ExpenseAnalysisService(new BedrockConfig().expenseAnalyzer(model(json),
                new ClassPathResource("prompts/expense-analysis.md")));
    }

    @Test
    void createsBedrockModelWithoutInvokingAws() {
        var model = new BedrockConfig().bedrockChatModel("eu-west-1", MODEL, "test", "test");
        assertEquals(MODEL, model.getDefaultOptions().getModel());
    }

    @Test
    void invoiceWithSeveralVatRatesAndWithholding() throws IOException {
        var analysis = service("""
                {"documentType":"INVOICE","invoiceNumber":"001","issueDate":"2026-09-30",
                 "supplier":{"name":"Proveedor","identity":"B12345678"},
                 "expenses":[{"baseAmount":15.03,"vatRate":21,"vatAmount":3.16,"taxCategory":"SUMINISTROS"},
                             {"baseAmount":9,"vatRate":10,"vatAmount":0.90,"taxCategory":"COMPRAS"}],
                 "withholdingTax":2.25,"total":25.84,"balanced":false,"warnings":[]}
                """).analyze(file);
        assertTrue(analysis.balanced());
        assertEquals("SUMINISTROS", analysis.expenses().getFirst().taxCategory());
        assertEquals("COMPRAS", analysis.expenses().getLast().taxCategory());
        assertEquals(LocalDate.of(2026, 9, 30), analysis.issueDate());
        assertEquals("001", analysis.invoiceNumber());
        assertTrue(analysis.warnings().isEmpty());
        verify(client).converse(argThat((ConverseRequest request) -> MODEL.equals(request.modelId())
                && request.messages().getFirst().content().stream().anyMatch(c -> c.document() != null
                && c.document().format() == DocumentFormat.PDF && c.document().name().equals("Factura"))));
    }

    @Test
    void flagsIncorrectTotalAndVat() throws IOException {
        for (String vat : new String[]{"2.10", "3.00"}) {
            var analysis = service("""
                    {"documentType":"TICKET","expenses":[{"baseAmount":10,"vatRate":21,"vatAmount":%s}],
                     "withholdingTax":0,"total":13,"balanced":true}
                    """.formatted(vat)).analyze(file);
            assertFalse(analysis.balanced());
            assertFalse(analysis.warnings().isEmpty());
        }
    }

    @Test
    void receiptWithoutVatNeedsReview() throws IOException {
        var analysis = service("""
                {"documentType":"RECEIPT","expenses":[{"baseAmount":79.83}],"withholdingTax":0,
                 "total":79.83,"warnings":["Falta NIF"]}
                """).analyze(file);
        assertFalse(analysis.balanced());
        assertTrue(analysis.warnings().contains("Falta NIF"));
        assertNull(analysis.expenses().getFirst().taxCategory());
    }

    @Test
    void rejectsInvalidAnswer() throws IOException {
        var service = service("{}");
        assertThrows(BadGatewayException.class, () -> service.analyze(file));
    }
}
