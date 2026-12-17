package com.erick.appseries.controller;

import com.erick.appseries.domain.MediaType;
import com.erick.appseries.dto.Dtos;
import com.erick.appseries.service.ExtraService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class ExtraController {
    private final ExtraService extra;
    public ExtraController(ExtraService extra) { this.extra = extra; }

    @GetMapping("/notifications")
    public List<Dtos.NotificationDto> notifications(@AuthenticationPrincipal Long userId) { return extra.notifications(userId); }
    @GetMapping("/notifications/unread")
    public Map<String, Long> unread(@AuthenticationPrincipal Long userId) { return Map.of("count", extra.unread(userId)); }
    @PostMapping("/notifications/{id}/read")
    public Map<String, Boolean> read(@AuthenticationPrincipal Long userId, @PathVariable Long id) { extra.markRead(userId, id); return Map.of("ok", true); }
    @PostMapping("/notifications/read-all")
    public Map<String, Boolean> readAll(@AuthenticationPrincipal Long userId) { extra.markAllRead(userId); return Map.of("ok", true); }
    @GetMapping("/calendar")
    public List<Dtos.CalendarDto> calendar(@AuthenticationPrincipal Long userId) { return extra.calendar(userId); }
    @GetMapping("/history")
    public List<Dtos.HistoryDto> history(@AuthenticationPrincipal Long userId) { return extra.history(userId); }
    @GetMapping("/lists")
    public List<Dtos.CustomListDto> lists(@AuthenticationPrincipal Long userId) { return extra.lists(userId); }
    @PostMapping("/lists") @ResponseStatus(HttpStatus.CREATED)
    public Dtos.CustomListDto createList(@AuthenticationPrincipal Long userId, @Valid @RequestBody Dtos.CreateListRequest r) { return extra.createList(userId, r.name()); }
    @DeleteMapping("/lists/{id}")
    public Map<String, Boolean> deleteList(@AuthenticationPrincipal Long userId, @PathVariable Long id) { extra.deleteList(userId, id); return Map.of("ok", true); }
    @PostMapping("/lists/{id}/items")
    public Map<String, Boolean> add(@AuthenticationPrincipal Long userId, @PathVariable Long id, @Valid @RequestBody Dtos.AddListItemRequest r) { extra.addToList(userId, id, r); return Map.of("ok", true); }
    @DeleteMapping("/lists/{id}/items/{mediaType}/{tmdbId}")
    public Map<String, Boolean> remove(@AuthenticationPrincipal Long userId, @PathVariable Long id, @PathVariable MediaType mediaType, @PathVariable Long tmdbId) { extra.removeFromList(userId, id, tmdbId, mediaType); return Map.of("ok", true); }
    @GetMapping("/stats/extra")
    public Map<String, Object> extraStats(@AuthenticationPrincipal Long userId) { return extra.extraStats(userId); }
}
