package es.upm.api.domain.services;

import es.upm.api.configurations.CompanyProfileProperties;
import es.upm.api.domain.model.CompanyProfile;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CompanyProfileService {
    private final CompanyProfileProperties properties;

    public CompanyProfile read() {
        return CompanyProfile.builder()
                .tradeName(this.properties.getTradeName())
                .streetAddress(this.properties.getStreetAddress())
                .postalCode(this.properties.getPostalCode())
                .city(this.properties.getCity())
                .province(this.properties.getProvince())
                .countryCode(this.properties.getCountryCode())
                .phone(this.properties.getPhone())
                .contactEmail(this.properties.getContactEmail())
                .website(this.properties.getWebsite())
                .legalName(this.properties.getLegalName())
                .taxId(this.properties.getTaxId())
                .bankAccount(this.properties.getBankAccount())
                .build();
    }
}
