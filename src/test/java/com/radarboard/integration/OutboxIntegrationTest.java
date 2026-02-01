package com.radarboard.integration;

import com.radarboard.domain.outbox.*;
import com.radarboard.domain.outbox.OutboxEvent.EventStatus;
import com.radarboard.domain.outbox.OutboxEvent.EventType;
import com.radarboard.scheduler.OutboxDispatcher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("integration")
class OutboxIntegrationTest {

    @Autowired
    private OutboxRepository outboxRepository;

    @Autowired
    private OutboxService outboxService;

    @Autowired
    private OutboxDispatcher outboxDispatcher;

    // Use test-specific aggregate IDs to avoid conflicts
    private static final String TEST_AGGREGATE_PREFIX = "INT_TEST_";

    @BeforeEach
    void setUp() {
        // Clean up events created by tests (those with test-specific prefix)
        outboxRepository.findAll().stream()
                .filter(e -> e.getAggregateId() != null && e.getAggregateId().startsWith(TEST_AGGREGATE_PREFIX))
                .forEach(outboxRepository::delete);
    }

    @Test
    void shouldPublishAndProcessOutboxEvent() {
        // Given: An outbox event is published with unique ID
        Long testHnId = System.nanoTime();
        String expectedAggregateId = String.valueOf(testHnId);
        outboxService.publishStoryIngested(testHnId, "Test AI Story");

        // Then: Event should be in PENDING status
        long pendingCount = outboxRepository.findByStatus(EventStatus.PENDING).stream()
                .filter(e -> e.getAggregateId().equals(expectedAggregateId))
                .count();
        assertThat(pendingCount).isEqualTo(1);

        // When: Dispatcher processes events
        outboxDispatcher.dispatch();

        // Then: Event should be marked as DONE
        var events = outboxRepository.findByStatus(EventStatus.DONE).stream()
                .filter(e -> e.getAggregateId().equals(expectedAggregateId))
                .toList();
        assertThat(events).hasSize(1);
        assertThat(events.get(0).getEventType()).isEqualTo(EventType.STORY_INGESTED);
        assertThat(events.get(0).getProcessedAt()).isNotNull();
    }

    @Test
    void shouldRetryFailedEvent() {
        // Given: An event that will fail (simulated by marking it)
        String aggregateId = TEST_AGGREGATE_PREFIX + "BOARD_" + System.nanoTime();
        OutboxEvent event = OutboxEvent.builder()
                .eventType(EventType.BOARD_UPDATED)
                .aggregateType("Board")
                .aggregateId(aggregateId)
                .payload(Map.of("board", "AI_TOP", "version", 1))
                .status(EventStatus.PENDING)
                .build();

        event = outboxRepository.save(event);

        // When: Event fails
        event.markFailed("Simulated failure");
        outboxRepository.save(event);

        // Then: Event should be in RETRY status with incremented retry count
        OutboxEvent updatedEvent = outboxRepository.findById(event.getId()).orElseThrow();
        assertThat(updatedEvent.getStatus()).isEqualTo(EventStatus.RETRY);
        assertThat(updatedEvent.getRetryCount()).isEqualTo(1);
        assertThat(updatedEvent.getNextRetryAt()).isAfter(LocalDateTime.now());
        assertThat(updatedEvent.getErrorMessage()).isEqualTo("Simulated failure");
    }

    @Test
    void shouldMarkEventAsFailedAfterMaxRetries() {
        // Given: An event at max retries
        String aggregateId = TEST_AGGREGATE_PREFIX + "BOOKMARK_" + System.nanoTime();
        OutboxEvent event = OutboxEvent.builder()
                .eventType(EventType.BOOKMARK_CREATED)
                .aggregateType("Bookmark")
                .aggregateId(aggregateId)
                .payload(Map.of("userId", 1L, "hnId", 12345L))
                .status(EventStatus.RETRY)
                .retryCount(2)  // Already retried twice
                .maxRetries(3)
                .build();

        event = outboxRepository.save(event);

        // When: Event fails again (3rd attempt)
        event.markFailed("Final failure");
        outboxRepository.save(event);

        // Then: Event should be permanently failed
        OutboxEvent updatedEvent = outboxRepository.findById(event.getId()).orElseThrow();
        assertThat(updatedEvent.getStatus()).isEqualTo(EventStatus.FAILED);
        assertThat(updatedEvent.getRetryCount()).isEqualTo(3);
    }

    @Test
    void shouldPublishMultipleEventTypes() {
        // Use unique IDs for this test
        long timestamp = System.nanoTime();
        Long storyId = 999900000L + timestamp % 100000;
        Long userId = 999900000L + (timestamp % 100000) + 1;

        // When: Multiple event types are published
        outboxService.publishStoryIngested(storyId, "Story " + timestamp);
        outboxService.publishStoryAiTagged(storyId, true, 5);
        outboxService.publishBoardUpdated(TEST_AGGREGATE_PREFIX + "AI_TOP_" + timestamp, 10);
        outboxService.publishBookmarkCreated(userId, storyId);
        outboxService.publishUserRegistered(userId, "test" + timestamp + "@example.com");

        // Then: These events should be pending
        // Note: We check that at least 5 pending events exist (there might be others)
        assertThat(outboxRepository.countPendingEvents()).isGreaterThanOrEqualTo(5);

        // When: Dispatcher processes all
        outboxDispatcher.dispatch();

        // Then: Events should be done
        var doneEvents = outboxRepository.findByStatus(EventStatus.DONE);
        assertThat(doneEvents.size()).isGreaterThanOrEqualTo(5);
    }

    @Test
    void shouldCalculateExponentialBackoff() {
        // Given: Events with different retry counts
        OutboxEvent event1 = createAndSaveEvent();
        OutboxEvent event2 = createAndSaveEvent();
        event2.setRetryCount(1);
        outboxRepository.save(event2);

        // When: Events fail
        event1.markFailed("First failure");
        event2.markFailed("Second failure");
        outboxRepository.save(event1);
        outboxRepository.save(event2);

        // Then: Retry delays should increase exponentially
        OutboxEvent updated1 = outboxRepository.findById(event1.getId()).orElseThrow();
        OutboxEvent updated2 = outboxRepository.findById(event2.getId()).orElseThrow();

        // First failure: ~30 seconds, Second failure: ~2 minutes
        assertThat(updated2.getNextRetryAt()).isAfter(updated1.getNextRetryAt());
    }

    private OutboxEvent createAndSaveEvent() {
        return outboxRepository.save(OutboxEvent.builder()
                .eventType(EventType.STORY_INGESTED)
                .aggregateType("Story")
                .aggregateId(TEST_AGGREGATE_PREFIX + System.nanoTime())
                .payload(Map.of("test", true))
                .status(EventStatus.PENDING)
                .build());
    }
}
