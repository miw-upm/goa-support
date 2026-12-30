package es.upm.api.domain.services;

import es.upm.api.domain.model.DocumentAnalysis;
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

@Service
@Log4j2
@RequiredArgsConstructor
public class DocumentAnalysisService {
    @FunctionalInterface
    public interface Analyzer {
        DocumentAnalysis analyze(Media media);
    }

    private final Analyzer analyzer;

    public DocumentAnalysis analyze(MultipartFile file) {
        if (!"pdf".equalsIgnoreCase(StringUtils.getFilenameExtension(file.getOriginalFilename()))
                || file.isEmpty() || file.getSize() > 4_500_000) {
            throw new BadRequestException("Se requiere un PDF no vacío de hasta 4,5 MB");
        }
        try {
            var media = Media.builder().mimeType(MediaType.APPLICATION_PDF).name("Documento").data(file.getBytes()).build();
            var result = analyzer.analyze(media);
            if (result == null || !StringUtils.hasText(result.title()) || !StringUtils.hasText(result.summary())) {
                throw new IllegalStateException("Respuesta de análisis incompleta");
            }
            return new DocumentAnalysis(result.title().strip(), result.summary().strip());
        } catch (IOException e) {
            throw new BadRequestException("No se pudo leer el documento");
        } catch (RuntimeException e) {
            log.warn("Document analysis failed: {}", e.getClass().getSimpleName());
            throw new BadGatewayException("No se pudo obtener un análisis válido del documento");
        }
    }
}
