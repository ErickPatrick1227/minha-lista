package com.erick.appseries.tmdb;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class BrazilReleaseResolverTest {

    private final BrazilReleaseResolver resolver = new BrazilReleaseResolver();
    private final LocalDate today = LocalDate.of(2026, 12, 15);

    private BrazilReleaseResolver.ProviderInfo provider(String name) {
        return new BrazilReleaseResolver.ProviderInfo(name, "https://logo/" + name);
    }

    @Test
    void tvComDataFuturaEProviderBrEhConfirmada() {
        var release = resolver.resolveTv(today.plusDays(3), List.of(provider("Netflix")), today);
        assertTrue(release.confirmedInBrazil());
        assertEquals(today.plusDays(3), release.brazilReleaseDate());
        assertEquals("Netflix", release.platformName());
    }

    @Test
    void tvComDataFuturaSemProviderBrNaoExpoeData() {
        var release = resolver.resolveTv(today.plusDays(3), List.of(), today);
        assertFalse(release.confirmedInBrazil());
        assertNull(release.brazilReleaseDate());
        assertNull(release.platformName());
    }

    @Test
    void tvSemDataNaoEhConfirmada() {
        var release = resolver.resolveTv(null, List.of(provider("Netflix")), today);
        assertFalse(release.confirmedInBrazil());
        assertNull(release.brazilReleaseDate());
    }

    @Test
    void tvComDataPassadaNaoEhConfirmada() {
        var release = resolver.resolveTv(today.minusDays(1), List.of(provider("Netflix")), today);
        assertFalse(release.confirmedInBrazil());
        assertNull(release.brazilReleaseDate());
    }

    @Test
    void filmeComEstreiaDeCinemaBrEhConfirmadoComoCinema() {
        var entries = List.of(new BrazilReleaseResolver.ReleaseEntry(3, today.plusDays(10)));
        var release = resolver.resolveMovie(entries, List.of(), List.of(), List.of(), today);
        assertTrue(release.confirmedInBrazil());
        assertEquals(today.plusDays(10), release.brazilReleaseDate());
        assertEquals("Cinema", release.platformName());
    }

    @Test
    void filmeDigitalBrUsaProviderBr() {
        var entries = List.of(new BrazilReleaseResolver.ReleaseEntry(4, today.plusDays(5)));
        var release = resolver.resolveMovie(
                entries, List.of(), List.of(provider("Amazon Video")), List.of(), today);
        assertTrue(release.confirmedInBrazil());
        assertEquals("Amazon Video", release.platformName());
    }

    @Test
    void filmeSemEntradaBrFuturaNaoExpoeData() {
        var entries = List.of(new BrazilReleaseResolver.ReleaseEntry(3, today.minusDays(30)));
        var release = resolver.resolveMovie(entries, List.of(provider("Netflix")), List.of(), List.of(), today);
        assertFalse(release.confirmedInBrazil());
        assertNull(release.brazilReleaseDate());
        assertNull(release.platformName());
    }

    @Test
    void filmeIgnoraTiposQueNaoSaoLancamento() {
        // Tipo 1 = premiere (festival), não conta como lançamento confirmado.
        var entries = List.of(new BrazilReleaseResolver.ReleaseEntry(1, today.plusDays(2)));
        var release = resolver.resolveMovie(entries, List.of(), List.of(), List.of(), today);
        assertFalse(release.confirmedInBrazil());
        assertNull(release.brazilReleaseDate());
    }

    @Test
    void filmeUsaAEntradaBrFuturaMaisProxima() {
        var entries = List.of(
                new BrazilReleaseResolver.ReleaseEntry(4, today.plusDays(40)),
                new BrazilReleaseResolver.ReleaseEntry(3, today.plusDays(10)));
        var release = resolver.resolveMovie(entries, List.of(), List.of(), List.of(), today);
        assertEquals(today.plusDays(10), release.brazilReleaseDate());
        assertEquals("Cinema", release.platformName());
    }
}
