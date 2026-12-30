package es.upm.api.configurations;

import es.upm.api.domain.model.DocumentAnalysis;
import es.upm.api.domain.model.ExpenseAnalysis;
import es.upm.api.domain.services.DocumentAnalysisService;
import es.upm.api.domain.services.ExpenseAnalysisService.Analyzer;
import org.springframework.ai.bedrock.converse.BedrockChatOptions;
import org.springframework.ai.bedrock.converse.BedrockProxyChatModel;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.Resource;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

@Configuration
public class BedrockConfig {
    @Bean
    @Profile("prod")
    ChatModel bedrockChatModel(@Value("${app.bedrock.region}") String region,
                               @Value("${app.bedrock.expense-analysis-model}") String model,
                               @Value("${app.s3.access-key-id}") String accessKeyId,
                               @Value("${app.s3.secret-access-key}") String secretAccessKey) {
        return BedrockProxyChatModel.builder()
                .region(Region.of(region))
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKeyId, secretAccessKey)))
                .options(BedrockChatOptions.builder().model(model).temperature(0.0).build())
                .build();
    }

    @Bean
    @Profile("prod")
    Analyzer expenseAnalyzer(ChatModel model, @Value("classpath:prompts/expense-analysis.md") Resource prompt) throws IOException {
        String instructions = prompt.getContentAsString(StandardCharsets.UTF_8);
        var converter = new BeanOutputConverter<>(ExpenseAnalysis.class);
        return media -> converter.convert(model.call(UserMessage.builder().text(instructions).media(media).build()));
    }

    @Bean
    @Profile("prod")
    DocumentAnalysisService.Analyzer documentAnalyzer(ChatModel model,
            @Value("classpath:prompts/document-analysis.md") Resource prompt) throws IOException {
        String instructions = prompt.getContentAsString(StandardCharsets.UTF_8);
        var converter = new BeanOutputConverter<>(DocumentAnalysis.class);
        return media -> converter.convert(model.call(UserMessage.builder().text(instructions).media(media).build()));
    }

    @Bean
    @Profile({"dev", "test"})
    DocumentAnalysisService.Analyzer simulatedDocumentAnalyzer() {
        return media -> new DocumentAnalysis("Nota simple de prueba – 12345",
                "Finca registral: 12345\nRegistro: Madrid nº 22\nAnálisis: simulado sin consultar Bedrock");
    }

    @Bean
    @Profile({"dev", "test"})
    Analyzer simulatedExpenseAnalyzer() {
        return media -> new ExpenseAnalysis(ExpenseAnalysis.DocumentType.INVOICE,
                new ExpenseAnalysis.Supplier("Proveedor de prueba", null), "TEST-001", LocalDate.now(),
                "Calefacción de prueba", List.of(new ExpenseAnalysis.Expense(new BigDecimal("100"), 21,
                        new BigDecimal("21"), "SUMINISTROS")),
                BigDecimal.ZERO, new BigDecimal("121"), true, List.of("Análisis simulado sin consultar Bedrock"));
    }
}
