package com.erick.appseries.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "watch_providers")
public class WatchProvider {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "title_id", nullable = false)
    private Title title;

    @Enumerated(EnumType.STRING)
    @Column(name = "provider_type", nullable = false)
    private ProviderType providerType;

    @Column(name = "provider_name", nullable = false)
    private String providerName;

    private String logoUrl;
    private Integer displayPriority;

    protected WatchProvider() {
    }

    public WatchProvider(Title title, ProviderType providerType, String providerName,
                         String logoUrl, Integer displayPriority) {
        this.title = title;
        this.providerType = providerType;
        this.providerName = providerName;
        this.logoUrl = logoUrl;
        this.displayPriority = displayPriority;
    }

    public Long getId() {
        return id;
    }

    public Title getTitle() {
        return title;
    }

    public ProviderType getProviderType() {
        return providerType;
    }

    public String getProviderName() {
        return providerName;
    }

    public String getLogoUrl() {
        return logoUrl;
    }

    public Integer getDisplayPriority() {
        return displayPriority;
    }
}
