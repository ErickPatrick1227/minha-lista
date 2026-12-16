package com.erick.appseries.controller;

import com.erick.appseries.dto.Dtos;
import com.erick.appseries.service.HomeService;
import com.erick.appseries.service.LibraryService;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class HomeController {

    private final HomeService homeService;
    private final LibraryService libraryService;

    public HomeController(HomeService homeService, LibraryService libraryService) {
        this.homeService = homeService;
        this.libraryService = libraryService;
    }

    @GetMapping("/home/continue-watching")
    public List<Dtos.ContinueWatchingDto> continueWatching(@AuthenticationPrincipal Long userId) {
        return homeService.continueWatching(userId);
    }

    @GetMapping("/upcoming")
    public List<Dtos.UpcomingDto> upcoming(@AuthenticationPrincipal Long userId) {
        return homeService.upcoming(userId);
    }

    @GetMapping("/stats")
    public Dtos.StatsDto stats(@AuthenticationPrincipal Long userId) {
        return homeService.stats(userId);
    }

    @GetMapping("/export.csv")
    public ResponseEntity<byte[]> exportCsv(@AuthenticationPrincipal Long userId) {
        byte[] body = homeService.exportCsv(userId).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"biblioteca.csv\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(body);
    }

    @DeleteMapping("/account/data")
    public ResponseEntity<Void> deleteAccountData(
            @AuthenticationPrincipal Long userId,
            @RequestBody(required = false) Dtos.DeleteDataRequest request) {
        libraryService.deleteAllUserData(userId, request == null ? null : request.confirmation());
        return ResponseEntity.noContent().build();
    }
}
