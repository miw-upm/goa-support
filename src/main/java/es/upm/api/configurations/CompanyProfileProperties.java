package es.upm.api.configurations;

import es.upm.api.domain.model.CompanyProfile;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties("app.company")
@Getter
@Setter
public class CompanyProfileProperties {
    private String tradeName;
    private String legalName;
    private String taxId;
    private String streetAddress;
    private String postalCode;
    private String city;
    private String province;
    private String countryCode;
    private String phone;
    private String contactEmail;
    private String website;
    private CompanyProfile.BankAccount bankAccount;
}
