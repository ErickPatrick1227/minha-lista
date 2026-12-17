package com.erick.appseries.controller;

import com.erick.appseries.domain.Category;
import com.erick.appseries.domain.MediaType;
import com.erick.appseries.dto.Dtos;
import com.erick.appseries.exception.ApiException;
import com.erick.appseries.service.CatalogService;
import java.util.List;
import java.util.Locale;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/catalog")
public class CatalogController {

    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/search")
    public List<Dtos.TitleSummaryDto> search(
            @RequestParam(name = "q", required = false) String query,
            @RequestParam(name = "category", required = false) Category category,
            @RequestParam(name = "genre", required = false) String genre,
            @RequestParam(name = "year", required = false) Integer year,
            @RequestParam(name = "minRating", required = false) Double minRating) {
        return catalogService.search(query, category).stream()
                .filter(s -> genre == null || s.genres().stream().anyMatch(g -> g.equalsIgnoreCase(genre)))
                .filter(s -> year == null || year.equals(s.year()))
                .filter(s -> minRating == null || (s.voteAverage() != null && s.voteAverage() >= minRating))
                .toList();
    }

    @GetMapping("/recommendations")
    public List<Dtos.TitleSummaryDto> recommendations(@AuthenticationPrincipal Long userId) {
        return catalogService.recommendations(userId);
    }

    @GetMapping("/suggestions")
    public List<Dtos.TitleSummaryDto> suggestions(
            @RequestParam(name = "category", required = false) Category category) {
        return catalogService.suggestions(category);
    }

    @GetMapping("/titles/{mediaType}/{tmdbId}")
    public Dtos.TitleDetailDto detail(
            @AuthenticationPrincipal Long userId,
            @PathVariable String mediaType,
            @PathVariable Long tmdbId) {
        return catalogService.detail(userId, parseMediaType(mediaType), tmdbId);
    }

    @GetMapping("/titles/tv/{tmdbId}/seasons/{seasonNumber}")
    public Dtos.SeasonDetailDto season(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long tmdbId,
            @PathVariable int seasonNumber) {
        return catalogService.season(userId, tmdbId, seasonNumber);
    }

    private MediaType parseMediaType(String value) {
        return switch (value.toLowerCase(Locale.ROOT)) {
            case "tv" -> MediaType.TV;
            case "movie" -> MediaType.MOVIE;
            default -> throw ApiException.notFound("Tipo de título não encontrado.");
        };
    }
}
