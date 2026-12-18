package com.erick.appseries.dto;

import com.erick.appseries.domain.Category;
import com.erick.appseries.domain.LibraryStatus;
import com.erick.appseries.domain.MediaType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public final class Dtos {

    private Dtos() {
    }

    public record RegisterRequest(
            @NotBlank(message = "Informe seu nome.") String name,
            @NotBlank(message = "Informe seu e-mail.")
            @Email(message = "Informe um e-mail válido.") String email,
            @NotBlank(message = "Informe uma senha.")
            @Size(min = 6, message = "A senha precisa ter pelo menos 6 caracteres.") String password) {
    }

    public record LoginRequest(
            @NotBlank(message = "Informe seu e-mail.")
            @Email(message = "Informe um e-mail válido.") String email,
            @NotBlank(message = "Informe sua senha.") String password) {
    }

    public record UserDto(Long id, String name, String email) {
    }

    public record AuthResponseDto(String token, UserDto user) {
    }

    public record MessageDto(String email, String message) {
    }

    public record VerifyEmailRequest(
            @NotBlank(message = "Informe seu e-mail.") @Email(message = "Informe um e-mail válido.") String email,
            @NotBlank(message = "Informe o código.") String code) {
    }

    public record EmailRequest(
            @NotBlank(message = "Informe seu e-mail.") @Email(message = "Informe um e-mail válido.") String email) {
    }

    public record ResetPasswordRequest(
            @NotBlank(message = "Informe seu e-mail.") @Email(message = "Informe um e-mail válido.") String email,
            @NotBlank(message = "Informe o código.") String code,
            @NotBlank(message = "Informe a nova senha.")
            @Size(min = 6, message = "A senha precisa ter pelo menos 6 caracteres.") String newPassword) {
    }

    public record TitleSummaryDto(
            Long tmdbId,
            MediaType mediaType,
            Category category,
            String name,
            String originalName,
            String posterUrl,
            String backdropUrl,
            String overview,
            Integer year,
            Double voteAverage,
            List<String> genres) {
    }

    public record SeasonSummaryDto(
            Integer seasonNumber,
            String name,
            Integer episodeCount,
            LocalDate airDate,
            String posterUrl,
            long watchedCount) {
    }

    public record NextEpisodeDto(
            Integer seasonNumber,
            Integer episodeNumber,
            String name,
            LocalDate airDate) {
    }

    public record ProviderDto(String name, String logoUrl) {
    }

    public record ProvidersDto(
            String link,
            List<ProviderDto> flatrate,
            List<ProviderDto> rent,
            List<ProviderDto> buy,
            List<ProviderDto> free,
            List<ProviderDto> ads) {

        public static ProvidersDto empty() {
            return new ProvidersDto(null, List.of(), List.of(), List.of(), List.of(), List.of());
        }
    }

    public record TitleDetailDto(
            Long tmdbId,
            MediaType mediaType,
            Category category,
            String name,
            String originalName,
            String posterUrl,
            String backdropUrl,
            String overview,
            Integer year,
            Double voteAverage,
            List<String> genres,
            String status,
            Integer numberOfSeasons,
            Integer numberOfEpisodes,
            Integer runtimeMinutes,
            List<SeasonSummaryDto> seasons,
            NextEpisodeDto nextEpisode,
            ProvidersDto providers,
            List<CastDto> cast,
            String trailerUrl,
            List<TitleSummaryDto> similar,
            CollectionDto collection,
            LibraryEntryDto library) {
    }

    public record CollectionDto(String name, List<TitleSummaryDto> items) {
    }

    public record EpisodeDto(
            Integer episodeNumber,
            String name,
            String overview,
            LocalDate airDate,
            Integer runtimeMinutes,
            String stillUrl,
            boolean watched) {
    }

    public record SeasonDetailDto(
            Integer seasonNumber,
            String name,
            List<EpisodeDto> episodes) {
    }

    public record LibraryEntryDto(
            Long id,
            Long tmdbId,
            MediaType mediaType,
            Category category,
            String name,
            String posterUrl,
            Integer year,
            LibraryStatus status,
            Integer rating,
            long watchedEpisodes,
            long totalEpisodes,
            Instant addedAt,
            Instant updatedAt,
            boolean favorite,
            Double voteAverage,
            Integer runtimeMinutes) {
    }

    public record CreateLibraryRequest(
            @NotNull(message = "Informe o título.") @Positive(message = "Título inválido.") Long tmdbId,
            @NotNull(message = "Informe o tipo do título.") MediaType mediaType,
            LibraryStatus status) {
    }

    public record PatchLibraryRequest(LibraryStatus status, Integer rating, Boolean favorite) {
    }

    public record ContinueWatchingDto(
            Long libraryEntryId,
            Long tmdbId,
            MediaType mediaType,
            Category category,
            String name,
            String posterUrl,
            Integer nextSeason,
            Integer nextEpisode,
            long watchedEpisodes,
            long totalEpisodes,
            int progressPercent) {
    }

    public record UpcomingDto(
            Long libraryEntryId,
            Long tmdbId,
            MediaType mediaType,
            Category category,
            String name,
            String posterUrl,
            Integer seasonNumber,
            Integer episodeNumber,
            String episodeName,
            LocalDate brazilReleaseDate,
            boolean confirmedInBrazil,
            String platformName,
            String platformLogoUrl) {
    }

    public record StatsDto(
            long watchedEpisodes,
            long watchedMovies,
            long totalMinutes,
            long titlesInLibrary,
            long completedTitles,
            Map<String, Long> byStatus) {
    }

    public record NotificationDto(Long id, Long tmdbId, MediaType mediaType, String message, boolean read, Instant createdAt, LocalDate releaseDate) {}
    public record CalendarDto(Long tmdbId, MediaType mediaType, Category category, String name, String posterUrl, Integer seasonNumber, Integer episodeNumber, String episodeName, LocalDate date, String platformName) {}
    public record HistoryDto(Long tmdbId, MediaType mediaType, Category category, String name, String posterUrl, Integer seasonNumber, Integer episodeNumber, Instant watchedAt, long episodeCount) {}
    public record CustomListDto(Long id, String name, List<LibraryEntryDto> items) {}
    public record CreateListRequest(@NotBlank(message = "Informe o nome da lista.") String name) {}
    public record AddListItemRequest(@NotNull Long tmdbId, @NotNull MediaType mediaType) {}
    public record CastDto(String name, String character, String photoUrl) {}
    public record DeleteDataRequest(String confirmation) {
    }
}
