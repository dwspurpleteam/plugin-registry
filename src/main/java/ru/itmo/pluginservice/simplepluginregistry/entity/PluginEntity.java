package ru.itmo.pluginservice.simplepluginregistry.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "plugins")
public class PluginEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private String id;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "description")
    private String description;

    @Column(name = "owner_id")
    private String ownerId;

    @Column(name = "owner_registration_date")
    private Long ownerRegistrationDate;

    protected PluginEntity() {
    }

    public PluginEntity(String id, String name, String description) {
        this(id, name, description, null, null);
    }

    public PluginEntity(String id, String name, String description, String ownerId, Long ownerRegistrationDate) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.ownerId = ownerId;
        this.ownerRegistrationDate = ownerRegistrationDate;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public Long getOwnerRegistrationDate() {
        return ownerRegistrationDate;
    }

    public void setOwner(String ownerId, long registrationDate) {
        this.ownerId = ownerId;
        this.ownerRegistrationDate = registrationDate;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }
}
