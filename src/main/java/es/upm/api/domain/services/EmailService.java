package es.upm.api.domain.services;

import es.upm.api.domain.model.Email;
import es.upm.miw.exception.BadGatewayException;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Objects;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final Optional<JavaMailSender> mailSender;
    @Value("${app.mail.from}")
    private String from;

    public void sendHtml(Email email) {
        sendHtml(email, null);
    }

    public void sendHtml(Email email, MultipartFile attachment) {
        mailSender.ifPresent(sender -> sendHtml(sender, email, attachment));
    }

    private void sendHtml(JavaMailSender sender, Email email, MultipartFile attachment) {
        try {
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(from);
            helper.setTo(email.getTo());
            helper.setSubject(email.getSubject());
            helper.setText(email.getBody(), true);

            if (attachment != null && !attachment.isEmpty()) {
                helper.addAttachment(
                        Objects.requireNonNull(attachment.getOriginalFilename()),
                        new ByteArrayResource(attachment.getBytes()),
                        "application/pdf"
                );
            }
            sender.send(message);
        } catch (MessagingException | IOException | MailException e) {
            throw new BadGatewayException("Error enviando email HTML.", e);
        }
    }
}
