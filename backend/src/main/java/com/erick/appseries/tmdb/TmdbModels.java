package com.erick.appseries.tmdb;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

public final class TmdbModels {

    private TmdbModels() {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SearchResponse(
            List<SearchItem> results,
            @JsonProperty("total_pages") Integer totalPages) {

        public List<SearchItem> safeResults() {
            return results == null ? List.of() : results;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SearchItem(
            Long id,
            @JsonProperty("media_type") String mediaType,
            String name,
            String title,
            @JsonProperty("original_name") String originalName,
            @JsonProperty("original_title") String originalTitle,
            @JsonProperty("poster_path") String posterPath,
            @JsonProperty("backdrop_path") String backdropPath,
            String overview,
            @JsonProperty("first_air_date") String firstAirDate,
            @JsonProperty("release_date") String releaseDate,
            @JsonProperty("vote_average") Double voteAverage,
            @JsonProperty("genre_ids") List<Integer> genreIds,
            @JsonProperty("original_language") String originalLanguage,
            @JsonProperty("origin_country") List<String> originCountry) {

        public String displayName() {
            return name != null ? name : title;
        }

        public String displayOriginalName() {
            return originalName != null ? originalName : originalTitle;
        }

        public LocalDate date() {
            return parseDate(firstAirDate != null ? firstAirDate : releaseDate);
        }

        public List<Integer> safeGenreIds() {
            return genreIds == null ? List.of() : genreIds;
        }

        public List<String> safeOriginCountry() {
            return originCountry == null ? List.of() : originCountry;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TitleDetail(
            Long id,
            String name,
            String title,
            @JsonProperty("original_name") String originalName,
            @JsonProperty("original_title") String originalTitle,
            String overview,
            @JsonProperty("poster_path") String posterPath,
            @JsonProperty("backdrop_path") String backdropPath,
            @JsonProperty("first_air_date") String firstAirDate,
            @JsonProperty("release_date") String releaseDate,
            @JsonProperty("vote_average") Double voteAverage,
            List<Genre> genres,
            @JsonProperty("original_language") String originalLanguage,
            @JsonProperty("origin_country") List<String> originCountry,
            @JsonProperty("production_countries") List<ProductionCountry> productionCountries,
            String status,
            @JsonProperty("number_of_seasons") Integer numberOfSeasons,
            @JsonProperty("number_of_episodes") Integer numberOfEpisodes,
            Integer runtime,
            @JsonProperty("episode_run_time") List<Integer> episodeRunTime,
            List<SeasonSummary> seasons,
            @JsonProperty("next_episode_to_air") NextEpisode nextEpisodeToAir,
            @JsonProperty("watch/providers") WatchProviders watchProviders,
            @JsonProperty("release_dates") ReleaseDates releaseDates,
            Credits credits,
            Videos videos,
            SearchResponse similar,
            SearchResponse recommendations,
            @JsonProperty("belongs_to_collection") CollectionRef belongsToCollection) {

        public String displayName() {
            return name != null ? name : title;
        }

        public String displayOriginalName() {
            return originalName != null ? originalName : originalTitle;
        }

        public LocalDate date() {
            return parseDate(firstAirDate != null ? firstAirDate : releaseDate);
        }

        public List<Genre> safeGenres() {
            return genres == null ? List.of() : genres;
        }

        public List<SeasonSummary> safeSeasons() {
            return seasons == null ? List.of() : seasons;
        }

        public List<String> countries() {
            if (originCountry != null && !originCountry.isEmpty()) {
                return originCountry;
            }
            if (productionCountries == null) {
                return List.of();
            }
            return productionCountries.stream()
                    .map(ProductionCountry::iso31661)
                    .filter(code -> code != null)
                    .toList();
        }

        public Integer runtimeMinutes(boolean movie) {
            if (movie) {
                return runtime;
            }
            if (episodeRunTime != null && !episodeRunTime.isEmpty()) {
                return episodeRunTime.get(0);
            }
            return null;
        }

        public ProviderRegion brazilProviders() {
            if (watchProviders == null || watchProviders.results() == null) {
                return null;
            }
            return watchProviders.results().get("BR");
        }

        public List<ReleaseDateEntry> brazilReleaseDates() {
            if (releaseDates == null || releaseDates.results() == null) {
                return List.of();
            }
            return releaseDates.results().stream()
                    .filter(result -> "BR".equals(result.iso31661()))
                    .flatMap(result -> result.safeReleaseDates().stream())
                    .toList();
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CollectionRef(Long id, String name) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CollectionDetail(Long id, String name, List<SearchItem> parts) {
        public List<SearchItem> safeParts() {
            return parts == null ? List.of() : parts;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Credits(List<CastMember> cast) { public List<CastMember> safeCast(){return cast==null?List.of():cast;} }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CastMember(String name, String character, @JsonProperty("profile_path") String profilePath) {}
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Videos(List<Video> results) { public List<Video> safeResults(){return results==null?List.of():results;} }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Video(String key, String site, String type) {}
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Genre(Integer id, String name) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ProductionCountry(@JsonProperty("iso_3166_1") String iso31661, String name) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SeasonSummary(
            @JsonProperty("season_number") Integer seasonNumber,
            String name,
            @JsonProperty("episode_count") Integer episodeCount,
            @JsonProperty("air_date") String airDate,
            @JsonProperty("poster_path") String posterPath) {

        public LocalDate airLocalDate() {
            return parseDate(airDate);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record NextEpisode(
            @JsonProperty("season_number") Integer seasonNumber,
            @JsonProperty("episode_number") Integer episodeNumber,
            String name,
            @JsonProperty("air_date") String airDate) {

        public LocalDate airLocalDate() {
            return parseDate(airDate);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record WatchProviders(Map<String, ProviderRegion> results) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ProviderRegion(
            String link,
            List<ProviderItem> flatrate,
            List<ProviderItem> rent,
            List<ProviderItem> buy,
            List<ProviderItem> free,
            List<ProviderItem> ads) {

        public List<ProviderItem> safeFlatrate() {
            return flatrate == null ? List.of() : flatrate;
        }

        public List<ProviderItem> safeRent() {
            return rent == null ? List.of() : rent;
        }

        public List<ProviderItem> safeBuy() {
            return buy == null ? List.of() : buy;
        }

        public List<ProviderItem> safeFree() {
            return free == null ? List.of() : free;
        }

        public List<ProviderItem> safeAds() {
            return ads == null ? List.of() : ads;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ProviderItem(
            @JsonProperty("provider_name") String providerName,
            @JsonProperty("logo_path") String logoPath,
            @JsonProperty("display_priority") Integer displayPriority) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ReleaseDates(List<ReleaseDateResult> results) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ReleaseDateResult(
            @JsonProperty("iso_3166_1") String iso31661,
            @JsonProperty("release_dates") List<ReleaseDateEntry> releaseDates) {

        public List<ReleaseDateEntry> safeReleaseDates() {
            return releaseDates == null ? List.of() : releaseDates;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ReleaseDateEntry(
            @JsonProperty("release_date") String releaseDate,
            Integer type) {

        public LocalDate localDate() {
            return parseDate(releaseDate);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SeasonDetail(
            @JsonProperty("season_number") Integer seasonNumber,
            String name,
            List<EpisodeItem> episodes) {

        public List<EpisodeItem> safeEpisodes() {
            return episodes == null ? List.of() : episodes;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record EpisodeItem(
            @JsonProperty("episode_number") Integer episodeNumber,
            String name,
            String overview,
            @JsonProperty("air_date") String airDate,
            Integer runtime,
            @JsonProperty("still_path") String stillPath) {

        public LocalDate airLocalDate() {
            return parseDate(airDate);
        }
    }

    static LocalDate parseDate(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        // release_dates vem como datetime ISO; interessa só a parte da data.
        String datePart = value.length() > 10 ? value.substring(0, 10) : value;
        try {
            return LocalDate.parse(datePart);
        } catch (DateTimeParseException ex) {
            return null;
        }
    }
}
