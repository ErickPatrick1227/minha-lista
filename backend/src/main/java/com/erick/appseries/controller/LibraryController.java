package com.erick.appseries.controller;

import com.erick.appseries.domain.LibraryStatus;
import com.erick.appseries.dto.Dtos;
import com.erick.appseries.service.LibraryService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/library")
public class LibraryController {

    private final LibraryService libraryService;

    public LibraryController(LibraryService libraryService) {
        this.libraryService = libraryService;
    }

    @GetMapping
    public List<Dtos.LibraryEntryDto> list(
            @AuthenticationPrincipal Long userId,
            @RequestParam(name = "status", required = false) LibraryStatus status) {
        return libraryService.list(userId, status);
    }

    @PostMapping
    public ResponseEntity<Dtos.LibraryEntryDto> add(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody Dtos.CreateLibraryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(libraryService.add(userId, request));
    }

    @PatchMapping("/{id}")
    public Dtos.LibraryEntryDto patch(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long id,
            @RequestBody Dtos.PatchLibraryRequest request) {
        return libraryService.patch(userId, id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long id) {
        libraryService.delete(userId, id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/episodes/{season}/{episode}/watched")
    public ResponseEntity<Void> markEpisodeWatched(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long id,
            @PathVariable int season,
            @PathVariable int episode) {
        libraryService.markEpisodeWatched(userId, id, season, episode);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/episodes/{season}/{episode}/watched-up-to")
    public ResponseEntity<Void> markWatchedUpTo(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long id,
            @PathVariable int season,
            @PathVariable int episode) {
        libraryService.markWatchedUpTo(userId, id, season, episode);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}/episodes/{season}/{episode}/watched")
    public ResponseEntity<Void> unmarkEpisodeWatched(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long id,
            @PathVariable int season,
            @PathVariable int episode) {
        libraryService.unmarkEpisodeWatched(userId, id, season, episode);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/seasons/{season}/watched")
    public ResponseEntity<Void> markSeasonWatched(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long id,
            @PathVariable int season) {
        libraryService.markSeasonWatched(userId, id, season);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}/seasons/{season}/watched")
    public ResponseEntity<Void> unmarkSeasonWatched(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long id,
            @PathVariable int season) {
        libraryService.unmarkSeasonWatched(userId, id, season);
        return ResponseEntity.noContent().build();
    }
}
