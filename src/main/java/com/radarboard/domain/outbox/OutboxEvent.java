package com.radarboard.domain.outbox;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.Map;

@Entity
@Table(name = "outbox_events")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OutboxEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_type", length = 50, nullable = false)
    @Enumerated(EnumType.STRING)
    private EventType eventType;

    @Column(name = "aggregate_type", length = 50, nullable = false)
    private String aggregateType;

    @Column(name = "aggregate_id", length = 100, nullable = false)
    private String aggregateId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload", columnDefinition = "jsonb", nullable = false)
    private Map<String, Object> payload;

    @Column(name = "status", length = 20, nullable = false)
    @Enumerated(EnumType.STRING)
    private EventStatus status;

    @Column(name = "retry_count")
    private Integer retryCount;

    @Column(name = "max_retries")
    private Integer maxRetries;

    @Column(name = "next_retry_at")
    private LocalDateTime nextRetryAt;

    @Column(name = "processed_at")
    private LocalDateTime processedAt;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (status == null) {
            status = EventStatus.PENDING;
        }
        if (retryCount == null) {
            retryCount = 0;
        }
        if (maxRetries == null) {
            maxRetries = 3;
        }
    }

    public void markDone() {
        this.status = EventStatus.DONE;
        this.processedAt = LocalDateTime.now();
    }

    public void markFailed(String errorMessage) {
        this.errorMessage = errorMessage;
        this.retryCount++;

        if (this.retryCount >= this.maxRetries) {
            this.status = EventStatus.FAILED;
        } else {
            this.status = EventStatus.RETRY;
            this.nextRetryAt = calculateNextRetry();
        }
    }

    private LocalDateTime calculateNextRetry() {
        // Exponential backoff: 30s, 2m, 8m
        int delaySeconds = (int) Math.pow(4, retryCount) * 30;
        return LocalDateTime.now().plusSeconds(delaySeconds);
    }

    public enum EventType {
        STORY_INGESTED,
        STORY_AI_TAGGED,
        BOARD_UPDATED,
        BOOKMARK_CREATED,
        BOOKMARK_DELETED,
        USER_REGISTERED
    }

    public enum EventStatus {
        PENDING,
        RETRY,
        DONE,
        FAILED
    }
}
