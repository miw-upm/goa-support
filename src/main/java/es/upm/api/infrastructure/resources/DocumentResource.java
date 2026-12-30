package es.upm.api.infrastructure.resources;

import es.upm.api.domain.services.DocumentService;
import es.upm.miw.security.Security;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping(DocumentResource.DOCUMENTS)
@PreAuthorize(Security.ADMIN_MANAGER_LAWYER_OPERATOR)
@RequiredArgsConstructor
public class DocumentResource {
    public static final String DOCUMENTS = "/documents";
    private final DocumentService documentService;

    @PreAuthorize(Security.ADMIN_MANAGER_LAWYER_OPERATOR_URL_TOKEN)
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaType.TEXT_PLAIN_VALUE)
    public String upload(@RequestParam String fileReference, @RequestPart MultipartFile file) {
        return this.documentService.upload(fileReference, file);
    }

    @GetMapping
    public ResponseEntity<Resource> read(@RequestParam String fileReference) {
        return this.documentService.read(fileReference)
                .map(content -> ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType(content.contentType()))
                        .body(content.resource()))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @DeleteMapping
    @PreAuthorize(Security.ADMIN)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@RequestParam String fileReference) {
        this.documentService.delete(fileReference);
    }
}
