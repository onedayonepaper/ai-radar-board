package com.radarboard.domain.story;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "story_ai_tags")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StoryAiTag {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "hn_id", nullable = false, unique = true)
    private Long hnId;

    @Column(name = "is_ai", nullable = false)
    private Boolean isAi;

    @Column(name = "match_score")
    private Integer matchScore;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "matched_keywords", columnDefinition = "text[]")
    private List<String> matchedKeywords;

    @Column(name = "analyzed_at")
    private LocalDateTime analyzedAt;

    @PrePersist
    protected void onCreate() {
        analyzedAt = LocalDateTime.now();
    }
}
