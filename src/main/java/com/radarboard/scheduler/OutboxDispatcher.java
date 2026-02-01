package com.radarboard.scheduler;

import com.radarboard.domain.outbox.OutboxEvent;
import com.radarboard.domain.outbox.OutboxRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class OutboxDispatcher {

    private final OutboxRepository outboxRepository;

    private static final int BATCH_SIZE = 50;

    @Scheduled(fixedDelay = 10000) // Every 10 seconds
    @Transactional
    public void dispatch() {
        List<OutboxEvent> events = outboxRepository.findPendingEvents(LocalDateTime.now(), BATCH_SIZE);

        if (events.isEmpty()) {
            return;
        }

        log.debug("Processing {} outbox events", events.size());

        for (OutboxEvent event : events) {
            try {
                processEvent(event);
                event.markDone();
                outboxRepository.save(event);
                log.debug("Processed event: id={}, type={}", event.getId(), event.getEventType());
            } catch (Exception e) {
                log.warn("Failed to process event {}: {}", event.getId(), e.getMessage());
                event.markFailed(e.getMessage());
                outboxRepository.save(event);
            }
        }
    }

    private void processEvent(OutboxEvent event) {
        // Event processing logic
        // In a real application, this would dispatch to different handlers
        // based on event type, send to message queue, etc.

        switch (event.getEventType()) {
            case STORY_INGESTED -> handleStoryIngested(event);
            case STORY_AI_TAGGED -> handleStoryAiTagged(event);
            case BOARD_UPDATED -> handleBoardUpdated(event);
            case BOOKMARK_CREATED -> handleBookmarkCreated(event);
            case USER_REGISTERED -> handleUserRegistered(event);
            default -> log.warn("Unknown event type: {}", event.getEventType());
        }
    }

    private void handleStoryIngested(OutboxEvent event) {
        // Could trigger notifications, analytics, etc.
        log.debug("Story ingested: {}", event.getAggregateId());
    }

    private void handleStoryAiTagged(OutboxEvent event) {
        // Could update search index, trigger recommendations, etc.
        log.debug("Story AI tagged: {}", event.getAggregateId());
    }

    private void handleBoardUpdated(OutboxEvent event) {
        // Could invalidate caches, notify subscribers, etc.
        log.debug("Board updated: {}", event.getAggregateId());
    }

    private void handleBookmarkCreated(OutboxEvent event) {
        // Could update user analytics, trigger related recommendations, etc.
        log.debug("Bookmark created: {}", event.getAggregateId());
    }

    private void handleUserRegistered(OutboxEvent event) {
        // Could send welcome email, create default collections, etc.
        log.debug("User registered: {}", event.getAggregateId());
    }

    @Scheduled(cron = "0 0 2 * * *") // Every day at 2 AM
    @Transactional
    public void cleanup() {
        LocalDateTime threshold = LocalDateTime.now().minusDays(7);
        int deleted = outboxRepository.deleteOldProcessedEvents(threshold);
        log.info("Cleaned up {} old outbox events", deleted);
    }
}
