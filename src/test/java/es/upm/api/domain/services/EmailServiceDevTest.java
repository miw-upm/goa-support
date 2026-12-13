package es.upm.api.domain.services;

import es.upm.api.domain.model.Email;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.mail.autoconfigure.MailSenderAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(classes = EmailService.class, properties = "spring.mail.host=localhost")
@ImportAutoConfiguration(MailSenderAutoConfiguration.class)
@ActiveProfiles("dev")
class EmailServiceDevTest {

    @Test
    void skipsEmailsWithAndWithoutAttachments(@Autowired ApplicationContext context,
                                              @Autowired EmailService emailService) {
        assertThat(context.getBeansOfType(JavaMailSender.class)).isEmpty();
        Email email = Email.builder().to("to@example.com").subject("Asunto").body("Hola").build();
        emailService.sendHtml(email);
        emailService.sendHtml(email, new MockMultipartFile("file", "test.pdf", "application/pdf", new byte[]{1}));
    }
}
