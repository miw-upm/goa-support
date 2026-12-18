package es.upm.api.domain.services;

import es.upm.api.domain.model.ExpenseAnalysis;
import es.upm.miw.exception.BadGatewayException;
import es.upm.miw.exception.BadRequestException;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.ai.content.Media;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Locale;

@Service
@Log4j2
@RequiredArgsConstructor
public class ExpenseAnalysisService {
    @FunctionalInterface
    public interface Analyzer {
        ExpenseAnalysis analyze(Media media);
    }

    private final Analyzer analyzer;

    public ExpenseAnalysis analyze(MultipartFile file) {
        String extension = StringUtils.getFilenameExtension(file.getOriginalFilename());
        MediaType type = switch (extension == null ? "" : extension.toLowerCase(Locale.ROOT)) {
            case "pdf" -> MediaType.APPLICATION_PDF;
            case "png" -> MediaType.IMAGE_PNG;
            case "jpg", "jpeg" -> MediaType.IMAGE_JPEG;
            default -> throw new BadRequestException("Se requiere una factura PDF, JPEG o PNG");
        };
        long maxBytes = type.equals(MediaType.APPLICATION_PDF) ? 4_500_000 : 3_750_000;
        if (file.isEmpty() || file.getSize() > maxBytes) {
            throw new BadRequestException("Documento vacío o superior a " + maxBytes + " bytes");
        }
        try {
            var media = Media.builder().mimeType(type).name("Factura").data(file.getBytes()).build();
            var result = this.analyzer.analyze(media);
            if (result == null || result.documentType() == null) {
                throw new IllegalStateException("Respuesta de análisis incompleta");
            }
            return result;
        } catch (IOException e) {
            throw new BadRequestException("No se pudo leer el documento");
        } catch (RuntimeException e) {
            log.warn("Expense analysis failed: {}", e.getClass().getSimpleName());
            throw new BadGatewayException("No se pudo obtener un análisis válido de la factura");
        }
    }
}
