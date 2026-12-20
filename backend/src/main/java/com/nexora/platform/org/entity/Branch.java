package com.nexora.platform.org.entity;

import com.nexora.platform.tenant.TenantScopedEntity;
import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "branches")
public class Branch extends TenantScopedEntity {

    @Id
    private UUID id;

    @Column(name = "country_entity_id", nullable = false)
    private UUID countryEntityId;

    @Column(nullable = false, length = 32)
    private String code;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(nullable = false, length = 100)
    private String city;

    @Column(length = 300)
    private String address;

    @Column(nullable = false, length = 64)
    private String timezone;

    @Column(name = "is_headquarters", nullable = false)
    private boolean headquarters = false;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getCountryEntityId() { return countryEntityId; }
    public void setCountryEntityId(UUID countryEntityId) { this.countryEntityId = countryEntityId; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getTimezone() { return timezone; }
    public void setTimezone(String timezone) { this.timezone = timezone; }
    public boolean isHeadquarters() { return headquarters; }
    public void setHeadquarters(boolean headquarters) { this.headquarters = headquarters; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
