package es.upm.api.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@Builder
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ConfigurationProperties("app.company")
public class CompanyProfile {
    private String tradeName;
    private String legalName;
    private String taxId;
    private String barRegistration;
    private String streetAddress;
    private String postalCode;
    private String city;
    private String province;
    private String countryCode;
    private String phone;
    private String contactEmail;
    private String administrationName;
    private String administrationEmail;
    private String privacyEmail;
    private String website;
    private String privacyPolicyUrl;
    private BankAccount bankAccount;

    public CompanyProfile ofSummary() {
        return CompanyProfile.builder()
                .tradeName(this.tradeName)
                .legalName(this.legalName)
                .taxId(this.taxId)
                .barRegistration(this.barRegistration)
                .streetAddress(this.streetAddress)
                .postalCode(this.postalCode)
                .city(this.city)
                .province(this.province)
                .countryCode(this.countryCode)
                .phone(this.phone)
                .contactEmail(this.contactEmail)
                .privacyEmail(this.privacyEmail)
                .website(this.website)
                .privacyPolicyUrl(this.privacyPolicyUrl)
                .build();
    }

    @Getter
    @Setter
    public static class BankAccount {
        private String iban;
        private String bankName;
        private String accountHolder;
    }
}
