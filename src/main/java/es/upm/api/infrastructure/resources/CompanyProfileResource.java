package es.upm.api.infrastructure.resources;

import es.upm.api.domain.model.CompanyProfile;
import es.upm.api.domain.services.CompanyProfileService;
import es.upm.miw.security.Security;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(CompanyProfileResource.COMPANY_PROFILE)
@RequiredArgsConstructor
public class CompanyProfileResource {
    public static final String COMPANY_PROFILE = "/company-profile";
    public static final String LOGO = "/logo";
    public static final String STAMP = "/stamp";
    public static final String FULL = "/full";
    private static final String LOGO_PATH = COMPANY_PROFILE + LOGO + ".png";
    private static final String STAMP_PATH = COMPANY_PROFILE + STAMP + ".png";

    private final CompanyProfileService companyProfileService;

    @PreAuthorize(Security.ALL)
    @GetMapping
    public CompanyProfile read() {
        return this.companyProfileService.read().ofSummary();
    }

    @PreAuthorize(Security.URL_TOKEN)
    @GetMapping(FULL)
    public CompanyProfile readFull() {
        return this.companyProfileService.read();
    }

    @PreAuthorize(Security.ALL)
    @GetMapping(value = LOGO, produces = MediaType.IMAGE_PNG_VALUE)
    public Resource logo() {
        return new ClassPathResource(LOGO_PATH);
    }

    @PreAuthorize(Security.URL_TOKEN)
    @GetMapping(value = STAMP, produces = MediaType.IMAGE_PNG_VALUE)
    public Resource stamp() {
        return new ClassPathResource(STAMP_PATH);
    }
}
