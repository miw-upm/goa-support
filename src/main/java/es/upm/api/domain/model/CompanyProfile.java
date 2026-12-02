package es.upm.api.domain.model;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Builder
public class CompanyProfile {
    private final String tradeName;
    private final String legalName;
    private final String taxId;
    private final String streetAddress;
    private final String postalCode;
    private final String city;
    private final String province;
    private final String countryCode;
    private final String phone;
    private final String contactEmail;
    private final String website;
    private final BankAccount bankAccount;

    public CompanyProfile ofSummary() {
        return CompanyProfile.builder()
                .tradeName(this.tradeName)
                .streetAddress(this.streetAddress)
                .postalCode(this.postalCode)
                .city(this.city)
                .province(this.province)
                .countryCode(this.countryCode)
                .phone(this.phone)
                .contactEmail(this.contactEmail)
                .website(this.website)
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
