package com.erick.appseries.tmdb;

import com.erick.appseries.config.AppProperties;
import com.erick.appseries.exception.ApiException;
import com.erick.appseries.exception.TmdbException;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Component
public class TmdbClient {

    private static final Logger log = LoggerFactory.getLogger(TmdbClient.class);
    private static final String BASE_URL = "https://api.themoviedb.org/3";

    private final RestClient restClient;
    private final String token;
    private final String apiKey;

    public TmdbClient(AppProperties properties) {
        this.token = properties.tmdb().token().trim();
        this.apiKey = properties.tmdb().apiKey().trim();

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(10));

        this.restClient = RestClient.builder()
                .baseUrl(BASE_URL)
                .requestFactory(requestFactory)
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    public TmdbModels.SearchResponse searchMulti(String query, int page, String language) {
        return search("/search/multi", query, page, language);
    }

    public TmdbModels.SearchResponse searchTv(String query, int page, String language) {
        return search("/search/tv", query, page, language);
    }

    public TmdbModels.SearchResponse searchMovie(String query, int page, String language) {
        return search("/search/movie", query, page, language);
    }

    public TmdbModels.SearchResponse trending(String mediaType) {
        return get("/trending/" + mediaType + "/week", baseParams(), TmdbModels.SearchResponse.class);
    }

    public TmdbModels.SearchResponse discoverTv(Map<String, String> extra) {
        Map<String, String> params = baseParams();
        params.putAll(extra);
        return get("/discover/tv", params, TmdbModels.SearchResponse.class);
    }

    public TmdbModels.SearchResponse discoverMovie(Map<String, String> extra) {
        Map<String, String> params = baseParams();
        params.putAll(extra);
        return get("/discover/movie", params, TmdbModels.SearchResponse.class);
    }

    public TmdbModels.TitleDetail tvDetail(Long tmdbId) {
        Map<String, String> params = baseParams();
        params.put("append_to_response", "watch/providers,credits,videos,similar,recommendations");
        return get("/tv/" + tmdbId, params, TmdbModels.TitleDetail.class);
    }

    public TmdbModels.TitleDetail movieDetail(Long tmdbId) {
        Map<String, String> params = baseParams();
        params.put("append_to_response", "watch/providers,release_dates,credits,videos,similar,recommendations");
        return get("/movie/" + tmdbId, params, TmdbModels.TitleDetail.class);
    }

    public TmdbModels.CollectionDetail collection(Long collectionId) {
        return get("/collection/" + collectionId, baseParams(), TmdbModels.CollectionDetail.class);
    }

    public TmdbModels.SeasonDetail tvSeason(Long tmdbId, int seasonNumber) {
        return get("/tv/" + tmdbId + "/season/" + seasonNumber, baseParams(), TmdbModels.SeasonDetail.class);
    }

    private TmdbModels.SearchResponse search(String path, String query, int page, String language) {
        Map<String, String> params = baseParams();
        params.put("language", language);
        params.put("query", query);
        params.put("page", String.valueOf(page));
        params.put("include_adult", "false");
        return get(path, params, TmdbModels.SearchResponse.class);
    }

    private Map<String, String> baseParams() {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("language", "pt-BR");
        return params;
    }

    private <T> T get(String path, Map<String, String> params, Class<T> type) {
        boolean useToken = !token.isEmpty();
        if (!useToken && apiKey.isEmpty()) {
            throw new TmdbException("A integração com o TMDB não está configurada no servidor.");
        }
        try {
            T body = restClient.get()
                    .uri(uriBuilder -> {
                        uriBuilder.path(path);
                        params.forEach((name, value) -> uriBuilder.queryParam(name, value));
                        if (!useToken) {
                            uriBuilder.queryParam("api_key", apiKey);
                        }
                        return uriBuilder.build();
                    })
                    .headers(headers -> {
                        if (useToken) {
                            headers.setBearerAuth(token);
                        }
                    })
                    .retrieve()
                    .body(type);
            if (body == null) {
                throw TmdbException.unavailable();
            }
            return body;
        } catch (RestClientResponseException ex) {
            int status = ex.getStatusCode().value();
            log.warn("TMDB respondeu {} em {}", status, path);
            if (status == 404) {
                throw ApiException.notFound("Título não encontrado no TMDB.");
            }
            if (status == 401 || status == 403) {
                throw new TmdbException("A integração com o TMDB não está configurada corretamente no servidor.");
            }
            throw TmdbException.unavailable();
        } catch (ResourceAccessException ex) {
            log.warn("Falha de rede ao chamar o TMDB em {}: {}", path, ex.getMessage());
            throw TmdbException.unavailable();
        }
    }
}
