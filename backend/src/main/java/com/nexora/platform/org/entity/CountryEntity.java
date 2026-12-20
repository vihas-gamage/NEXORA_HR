package com.nexora.platform.org.entity;

import com.nexora.platform.tenant.TenantScopedEntity;
import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "country_entities")
public class CountryEntity extends TenantScopedEntity {

    @Id
    private UUID id;

    @Column(name = "country_code", nullable = false, length = 2)
    private String countryCode;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(name = "registration_number", length = 80)
    private String registrationNumber;

    @Column(name = "currency_code", nullable = false, length = 3)
    private String currencyCode;

    @Column(nullable = false, length = 64)
    private String timezone;

    @Column(name = "default_language", nullable = false, length = 12)
    private String defaultLanguage = "en";

    @Column(name = "working_days_json", nullable = false, columnDefinition = "TEXT")
    private String workingDaysJson = "[\"MON\",\"TUE\",\"WED\",\"THU\",\"FRI\"]";

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getCountryCode() { return countryCode; }
    public void setCountryCode(String countryCode) { this.countryCode = countryCode; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getRegistrationNumber() { return registrationNumber; }
    public void setRegistrationNumber(String registrationNumber) { this.registrationNumber = registrationNumber; }
    public String getCurrencyCode() { return currencyCode; }
    public void setCurrencyCode(String currencyCode) { this.currencyCode = currencyCode; }
    public String getTimezone() { return timezone; }
    public void setTimezone(String timezone) { this.timezone = timezone; }
    public String getDefaultLanguage() { return defaultLanguage; }
    public void setDefaultLanguage(String defaultLanguage) { this.defaultLanguage = defaultLanguage; }
    public String getWorkingDaysJson() { return workingDaysJson; }
    public void setWorkingDaysJson(String workingDaysJson) { this.workingDaysJson = workingDaysJson; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
