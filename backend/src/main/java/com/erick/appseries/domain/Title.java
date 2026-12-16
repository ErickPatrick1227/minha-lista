package com.erick.appseries.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "titles", uniqueConstraints = @UniqueConstraint(columnNames = {"tmdb_id", "media_type"}))
public class Title {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tmdb_id", nullable = false)
    private Long tmdbId;

    @Enumerated(EnumType.STRING)
    @Column(name = "media_type", nullable = false)
    private MediaType mediaType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Category category;

    @Column(nullable = false)
    private String name;

    private String originalName;
    private String posterUrl;
    private String backdropUrl;

    @Column(columnDefinition = "text")
    private String overview;

    private Integer releaseYear;
    private LocalDate releaseDate;
    private Double voteAverage;

    @Column(columnDefinition = "text")
    private String genresJson;

    private String status;
    private Integer numberOfSeasons;
    private Integer numberOfEpisodes;
    private Integer runtimeMinutes;

    private Integer nextSeasonNumber;
    private Integer nextEpisodeNumber;
    private String nextEpisodeName;
    private LocalDate nextAirDate;

    private LocalDate brazilReleaseDate;

    @Column(nullable = false)
    private boolean confirmedInBrazil;

    private String platformName;
    private String platformLogoUrl;
    private String providersLink;

    @Column(columnDefinition = "timestamptz")
    private Instant lastRefreshedAt;

    protected Title() {
    }

    public Title(Long tmdbId, MediaType mediaType) {
        this.tmdbId = tmdbId;
        this.mediaType = mediaType;
    }

    public Long getId() {
        return id;
    }

    public Long getTmdbId() {
        return tmdbId;
    }

    public MediaType getMediaType() {
        return mediaType;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getOriginalName() {
        return originalName;
    }

    public void setOriginalName(String originalName) {
        this.originalName = originalName;
    }

    public String getPosterUrl() {
        return posterUrl;
    }

    public void setPosterUrl(String posterUrl) {
        this.posterUrl = posterUrl;
    }

    public String getBackdropUrl() {
        return backdropUrl;
    }

    public void setBackdropUrl(String backdropUrl) {
        this.backdropUrl = backdropUrl;
    }

    public String getOverview() {
        return overview;
    }

    public void setOverview(String overview) {
        this.overview = overview;
    }

    public Integer getReleaseYear() {
        return releaseYear;
    }

    public void setReleaseYear(Integer releaseYear) {
        this.releaseYear = releaseYear;
    }

    public LocalDate getReleaseDate() {
        return releaseDate;
    }

    public void setReleaseDate(LocalDate releaseDate) {
        this.releaseDate = releaseDate;
    }

    public Double getVoteAverage() {
        return voteAverage;
    }

    public void setVoteAverage(Double voteAverage) {
        this.voteAverage = voteAverage;
    }

    public String getGenresJson() {
        return genresJson;
    }

    public void setGenresJson(String genresJson) {
        this.genresJson = genresJson;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getNumberOfSeasons() {
        return numberOfSeasons;
    }

    public void setNumberOfSeasons(Integer numberOfSeasons) {
        this.numberOfSeasons = numberOfSeasons;
    }

    public Integer getNumberOfEpisodes() {
        return numberOfEpisodes;
    }

    public void setNumberOfEpisodes(Integer numberOfEpisodes) {
        this.numberOfEpisodes = numberOfEpisodes;
    }

    public Integer getRuntimeMinutes() {
        return runtimeMinutes;
    }

    public void setRuntimeMinutes(Integer runtimeMinutes) {
        this.runtimeMinutes = runtimeMinutes;
    }

    public Integer getNextSeasonNumber() {
        return nextSeasonNumber;
    }

    public void setNextSeasonNumber(Integer nextSeasonNumber) {
        this.nextSeasonNumber = nextSeasonNumber;
    }

    public Integer getNextEpisodeNumber() {
        return nextEpisodeNumber;
    }

    public void setNextEpisodeNumber(Integer nextEpisodeNumber) {
        this.nextEpisodeNumber = nextEpisodeNumber;
    }

    public String getNextEpisodeName() {
        return nextEpisodeName;
    }

    public void setNextEpisodeName(String nextEpisodeName) {
        this.nextEpisodeName = nextEpisodeName;
    }

    public LocalDate getNextAirDate() {
        return nextAirDate;
    }

    public void setNextAirDate(LocalDate nextAirDate) {
        this.nextAirDate = nextAirDate;
    }

    public LocalDate getBrazilReleaseDate() {
        return brazilReleaseDate;
    }

    public void setBrazilReleaseDate(LocalDate brazilReleaseDate) {
        this.brazilReleaseDate = brazilReleaseDate;
    }

    public boolean isConfirmedInBrazil() {
        return confirmedInBrazil;
    }

    public void setConfirmedInBrazil(boolean confirmedInBrazil) {
        this.confirmedInBrazil = confirmedInBrazil;
    }

    public String getPlatformName() {
        return platformName;
    }

    public void setPlatformName(String platformName) {
        this.platformName = platformName;
    }

    public String getPlatformLogoUrl() {
        return platformLogoUrl;
    }

    public void setPlatformLogoUrl(String platformLogoUrl) {
        this.platformLogoUrl = platformLogoUrl;
    }

    public String getProvidersLink() {
        return providersLink;
    }

    public void setProvidersLink(String providersLink) {
        this.providersLink = providersLink;
    }

    public Instant getLastRefreshedAt() {
        return lastRefreshedAt;
    }

    public void setLastRefreshedAt(Instant lastRefreshedAt) {
        this.lastRefreshedAt = lastRefreshedAt;
    }
}
