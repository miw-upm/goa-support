package es.upm.api.infrastructure.resources;

import es.upm.api.domain.model.DocumentAnalysis;
import es.upm.api.domain.services.DocumentAnalysisService;
import es.upm.miw.security.Security;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping(DocumentAnalysisResource.DOCUMENT_ANALYSES)
@PreAuthorize(Security.ADMIN_MANAGER_LAWYER_OPERATOR)
@RequiredArgsConstructor
public class DocumentAnalysisResource {
    public static final String DOCUMENT_ANALYSES = "/document-analyses";
    private final DocumentAnalysisService documentAnalysisService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public DocumentAnalysis analyze(@RequestPart("file") MultipartFile file) {
        return this.documentAnalysisService.analyze(file);
    }
}
