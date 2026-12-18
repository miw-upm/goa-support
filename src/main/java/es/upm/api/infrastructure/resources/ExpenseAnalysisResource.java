package es.upm.api.infrastructure.resources;

import es.upm.api.domain.model.ExpenseAnalysis;
import es.upm.api.domain.services.ExpenseAnalysisService;
import es.upm.miw.security.Security;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping(ExpenseAnalysisResource.EXPENSE_ANALYSES)
@PreAuthorize(Security.ADMIN_MANAGER_LAWYER_OPERATOR)
@RequiredArgsConstructor
public class ExpenseAnalysisResource {
    public static final String EXPENSE_ANALYSES = "/expense-analyses";
    private final ExpenseAnalysisService expenseAnalysisService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ExpenseAnalysis analyze(@RequestPart("file") MultipartFile file) {
        return this.expenseAnalysisService.analyze(file);
    }
}
