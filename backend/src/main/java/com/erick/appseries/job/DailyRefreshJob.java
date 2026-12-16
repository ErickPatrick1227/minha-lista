package com.erick.appseries.job;

import com.erick.appseries.domain.Title;
import com.erick.appseries.repository.LibraryEntryRepository;
import com.erick.appseries.service.CatalogService;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class DailyRefreshJob {

    private static final Logger log = LoggerFactory.getLogger(DailyRefreshJob.class);

    private final LibraryEntryRepository libraryEntryRepository;
    private final CatalogService catalogService;

    public DailyRefreshJob(LibraryEntryRepository libraryEntryRepository, CatalogService catalogService) {
        this.libraryEntryRepository = libraryEntryRepository;
        this.catalogService = catalogService;
    }

    @Scheduled(cron = "${app.refresh.cron:0 0 4 * * *}", zone = "America/Sao_Paulo")
    public void refreshLibraryTitles() {
        List<Title> titles = libraryEntryRepository.findDistinctTitlesInLibraries();
        log.info("Atualização diária: {} título(s) em bibliotecas", titles.size());
        for (Title title : titles) {
            try {
                catalogService.refreshTitle(title);
            } catch (Exception ex) {
                log.warn("Falha ao atualizar {}/{} ({}): {}",
                        title.getMediaType(), title.getTmdbId(), title.getName(), ex.getMessage());
            }
        }
    }
}
