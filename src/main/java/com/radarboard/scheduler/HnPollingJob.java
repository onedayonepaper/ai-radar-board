package com.radarboard.scheduler;

import com.radarboard.domain.story.AiTaggingService;
import com.radarboard.domain.story.StoryIngestionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class HnPollingJob {

    private final StoryIngestionService ingestionService;
    private final AiTaggingService aiTaggingService;

    @Scheduled(fixedDelayString = "${app.hn.polling-interval:60000}")
    public void pollHackerNews() {
        log.info("Starting HN polling job");

        // Ingest stories from all sources
        ingestionService.ingestTopStories()
                .doOnSuccess(count -> log.debug("Ingested {} top stories", count))
                .subscribe();

        ingestionService.ingestNewStories()
                .doOnSuccess(count -> log.debug("Ingested {} new stories", count))
                .subscribe();

        ingestionService.ingestBestStories()
                .doOnSuccess(count -> {
                    log.debug("Ingested {} best stories", count);
                    // Tag new stories after ingestion
                    aiTaggingService.tagUntaggedStories();
                })
                .subscribe();
    }
}
