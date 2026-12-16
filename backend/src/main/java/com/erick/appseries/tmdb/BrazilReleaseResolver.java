package com.erick.appseries.tmdb;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Regra da data brasileira: data e contagem regressiva só existem com lançamento
 * confirmado no Brasil. Sem confirmação, brazilReleaseDate e plataforma são null
 * e o front mostra apenas "Em breve" — nunca a data estrangeira.
 */
@Component
public class BrazilReleaseResolver {

    public record ProviderInfo(String name, String logoUrl) {
    }

    public record ReleaseEntry(Integer type, LocalDate date) {
    }

    public record BrazilRelease(boolean confirmedInBrazil, LocalDate brazilReleaseDate,
                                String platformName, String platformLogoUrl) {

        public static BrazilRelease unconfirmed() {
            return new BrazilRelease(false, null, null, null);
        }
    }

    // Tipos TMDB: 3 = cinema, 4 = digital, 5 = físico.
    private static final int TYPE_THEATRICAL = 3;
    private static final int TYPE_DIGITAL = 4;
    private static final int TYPE_PHYSICAL = 5;

    /**
     * TV: confirmado apenas se o próximo episódio tem data futura E o título já
     * está numa plataforma de assinatura no Brasil (provider flatrate BR).
     */
    public BrazilRelease resolveTv(LocalDate nextEpisodeAirDate, List<ProviderInfo> flatrateBr, LocalDate today) {
        if (nextEpisodeAirDate == null || nextEpisodeAirDate.isBefore(today)) {
            return BrazilRelease.unconfirmed();
        }
        if (flatrateBr == null || flatrateBr.isEmpty()) {
            return BrazilRelease.unconfirmed();
        }
        ProviderInfo platform = flatrateBr.get(0);
        return new BrazilRelease(true, nextEpisodeAirDate, platform.name(), platform.logoUrl());
    }

    /**
     * Filme: confirmado apenas com entrada BR futura em release_dates
     * (cinema, digital ou físico). Cinema vira plataforma "Cinema"; digital/físico
     * usa o primeiro provider BR de assinatura, aluguel ou compra.
     */
    public BrazilRelease resolveMovie(List<ReleaseEntry> brazilEntries,
                                      List<ProviderInfo> flatrateBr,
                                      List<ProviderInfo> rentBr,
                                      List<ProviderInfo> buyBr,
                                      LocalDate today) {
        if (brazilEntries == null) {
            return BrazilRelease.unconfirmed();
        }
        ReleaseEntry earliest = brazilEntries.stream()
                .filter(entry -> entry.date() != null && !entry.date().isBefore(today))
                .filter(entry -> entry.type() != null
                        && (entry.type() == TYPE_THEATRICAL
                        || entry.type() == TYPE_DIGITAL
                        || entry.type() == TYPE_PHYSICAL))
                .min(Comparator.comparing(ReleaseEntry::date).thenComparing(ReleaseEntry::type))
                .orElse(null);
        if (earliest == null) {
            return BrazilRelease.unconfirmed();
        }
        if (earliest.type() == TYPE_THEATRICAL) {
            return new BrazilRelease(true, earliest.date(), "Cinema", null);
        }
        ProviderInfo platform = firstOf(flatrateBr, rentBr, buyBr);
        if (platform == null) {
            return new BrazilRelease(true, earliest.date(), "Digital", null);
        }
        return new BrazilRelease(true, earliest.date(), platform.name(), platform.logoUrl());
    }

    @SafeVarargs
    private ProviderInfo firstOf(List<ProviderInfo>... lists) {
        for (List<ProviderInfo> list : lists) {
            if (list != null && !list.isEmpty()) {
                return list.get(0);
            }
        }
        return null;
    }
}
