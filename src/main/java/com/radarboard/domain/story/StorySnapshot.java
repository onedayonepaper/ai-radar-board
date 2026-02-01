package com.radarboard.domain.story;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "story_snapshots")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StorySnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "hn_id", nullable = false)
    private Long hnId;

    @Column(name = "bucket_ts", nullable = false)
    private LocalDateTime bucketTs;

    @Column(name = "score")
    private Integer score;

    @Column(name = "descendants")
    private Integer descendants;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
