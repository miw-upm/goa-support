package es.upm.api.domain.services;

import es.upm.api.domain.model.CompanyProfile;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CompanyProfileService {
    private final CompanyProfile profile;

    public CompanyProfile read() {
        return this.profile;
    }
}
