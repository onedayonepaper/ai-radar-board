package com.radarboard.domain.outbox;

import com.radarboard.domain.outbox.OutboxEvent.EventType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class OutboxService {

    private final OutboxRepository outboxRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public OutboxEvent publish(EventType eventType, String aggregateType, String aggregateId, Map<String, Object> payload) {
        OutboxEvent event = OutboxEvent.builder()
                .eventType(eventType)
                .aggregateType(aggregateType)
                .aggregateId(aggregateId)
                .payload(payload)
                .build();

        event = outboxRepository.save(event);
        log.debug("Published outbox event: type={}, aggregate={}:{}", eventType, aggregateType, aggregateId);
        return event;
    }

    public void publishStoryIngested(Long hnId, String title) {
        publish(EventType.STORY_INGESTED, "Story", hnId.toString(), Map.of(
                "hnId", hnId,
                "title", title
        ));
    }

    public void publishStoryAiTagged(Long hnId, boolean isAi, int score) {
        publish(EventType.STORY_AI_TAGGED, "Story", hnId.toString(), Map.of(
                "hnId", hnId,
                "isAi", isAi,
                "matchScore", score
        ));
    }

    public void publishBoardUpdated(String board, long version) {
        publish(EventType.BOARD_UPDATED, "Board", board, Map.of(
                "board", board,
                "version", version
        ));
    }

    public void publishBookmarkCreated(Long userId, Long hnId) {
        publish(EventType.BOOKMARK_CREATED, "Bookmark", hnId.toString(), Map.of(
                "userId", userId,
                "hnId", hnId
        ));
    }

    public void publishUserRegistered(Long userId, String email) {
        publish(EventType.USER_REGISTERED, "User", userId.toString(), Map.of(
                "userId", userId,
                "email", email
        ));
    }
}
