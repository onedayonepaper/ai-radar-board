package com.radarboard.infrastructure.hn;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class HnApiClient {

    private final WebClient hnWebClient;

    public Mono<List<Long>> getTopStories() {
        return hnWebClient.get()
                .uri("/topstories.json")
                .retrieve()
                .bodyToMono(Long[].class)
                .map(List::of)
                .timeout(Duration.ofSeconds(10))
                .doOnError(e -> log.error("Failed to fetch top stories", e))
                .onErrorReturn(List.of());
    }

    public Mono<List<Long>> getNewStories() {
        return hnWebClient.get()
                .uri("/newstories.json")
                .retrieve()
                .bodyToMono(Long[].class)
                .map(List::of)
                .timeout(Duration.ofSeconds(10))
                .doOnError(e -> log.error("Failed to fetch new stories", e))
                .onErrorReturn(List.of());
    }

    public Mono<List<Long>> getBestStories() {
        return hnWebClient.get()
                .uri("/beststories.json")
                .retrieve()
                .bodyToMono(Long[].class)
                .map(List::of)
                .timeout(Duration.ofSeconds(10))
                .doOnError(e -> log.error("Failed to fetch best stories", e))
                .onErrorReturn(List.of());
    }

    @SuppressWarnings("unchecked")
    public Mono<Map<String, Object>> getItem(Long itemId) {
        return hnWebClient.get()
                .uri("/item/{id}.json", itemId)
                .retrieve()
                .bodyToMono(Map.class)
                .map(m -> (Map<String, Object>) m)
                .timeout(Duration.ofSeconds(5))
                .doOnError(e -> log.warn("Failed to fetch item {}: {}", itemId, e.getMessage()))
                .onErrorReturn(Map.of());
    }

    public Flux<Map<String, Object>> getItems(List<Long> itemIds, int concurrency) {
        return Flux.fromIterable(itemIds)
                .flatMap(this::getItem, concurrency)
                .filter(item -> !item.isEmpty());
    }
}
