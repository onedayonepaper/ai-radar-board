package com.radarboard.domain.story;

import com.radarboard.infrastructure.hn.HnApiClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class StoryIngestionService {

    private final HnApiClient hnApiClient;
    private final StoryRepository storyRepository;
    private final StorySnapshotRepository snapshotRepository;

    @Value("${app.hn.max-concurrent-requests:10}")
    private int maxConcurrentRequests;

    public Mono<Integer> ingestTopStories() {
        return ingestStories(hnApiClient.getTopStories(), "top");
    }

    public Mono<Integer> ingestNewStories() {
        return ingestStories(hnApiClient.getNewStories(), "new");
    }

    public Mono<Integer> ingestBestStories() {
        return ingestStories(hnApiClient.getBestStories(), "best");
    }

    private Mono<Integer> ingestStories(Mono<List<Long>> storyIdsMono, String source) {
        return storyIdsMono
                .flatMap(storyIds -> {
                    if (storyIds.isEmpty()) {
                        return Mono.just(0);
                    }

                    // Limit to first 200 stories
                    List<Long> limitedIds = storyIds.stream().limit(200).toList();
                    log.info("Fetching {} {} stories", limitedIds.size(), source);

                    return hnApiClient.getItems(limitedIds, maxConcurrentRequests)
                            .collectList()
                            .map(items -> {
                                saveStories(items);
                                return items.size();
                            });
                })
                .doOnSuccess(count -> log.info("Ingested {} stories from {}", count, source))
                .doOnError(e -> log.error("Failed to ingest {} stories", source, e))
                .onErrorReturn(0);
    }

    @Transactional
    public void saveStories(List<Map<String, Object>> items) {
        LocalDateTime bucketTs = LocalDateTime.now().withMinute(0).withSecond(0).withNano(0);

        for (Map<String, Object> item : items) {
            try {
                Story story = mapToStory(item);
                if (story != null && story.getTitle() != null) {
                    storyRepository.save(story);
                    saveSnapshot(story, bucketTs);
                }
            } catch (Exception e) {
                log.warn("Failed to save story: {}", e.getMessage());
            }
        }
    }

    private Story mapToStory(Map<String, Object> item) {
        if (item == null || item.isEmpty()) {
            return null;
        }

        Long id = getLong(item, "id");
        if (id == null) {
            return null;
        }

        String type = getString(item, "type");
        if (!"story".equals(type) && !"job".equals(type) && !"poll".equals(type)) {
            return null;
        }

        String title = getString(item, "title");
        if (title == null || title.isBlank()) {
            return null;
        }

        Long timeEpoch = getLong(item, "time");
        LocalDateTime hnTime = timeEpoch != null
                ? LocalDateTime.ofInstant(Instant.ofEpochSecond(timeEpoch), ZoneOffset.UTC)
                : null;

        return Story.builder()
                .hnId(id)
                .type(type)
                .title(title)
                .url(getString(item, "url"))
                .byUser(getString(item, "by"))
                .hnTime(hnTime)
                .score(getInt(item, "score"))
                .descendants(getInt(item, "descendants"))
                .rawJson(item)
                .build();
    }

    private void saveSnapshot(Story story, LocalDateTime bucketTs) {
        if (!snapshotRepository.existsByHnIdAndBucketTs(story.getHnId(), bucketTs)) {
            StorySnapshot snapshot = StorySnapshot.builder()
                    .hnId(story.getHnId())
                    .bucketTs(bucketTs)
                    .score(story.getScore() != null ? story.getScore() : 0)
                    .descendants(story.getDescendants() != null ? story.getDescendants() : 0)
                    .build();
            snapshotRepository.save(snapshot);
        }
    }

    private String getString(Map<String, Object> map, String key) {
        Object value = map.get(key);
        return value != null ? value.toString() : null;
    }

    private Long getLong(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value == null) return null;
        if (value instanceof Number) return ((Number) value).longValue();
        try {
            return Long.parseLong(value.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Integer getInt(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value == null) return 0;
        if (value instanceof Number) return ((Number) value).intValue();
        try {
            return Integer.parseInt(value.toString());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
