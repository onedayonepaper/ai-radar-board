package com.radarboard.domain.story;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface StoryRepository extends JpaRepository<Story, Long> {

    @Query("SELECT s.hnId FROM Story s WHERE s.hnId IN :hnIds")
    List<Long> findExistingIds(@Param("hnIds") List<Long> hnIds);

    @Query("SELECT s FROM Story s WHERE s.lastFetchedAt < :threshold ORDER BY s.lastFetchedAt ASC")
    List<Story> findStaleStories(@Param("threshold") LocalDateTime threshold);

    @Query("SELECT s FROM Story s JOIN StoryAiTag t ON s.hnId = t.hnId WHERE t.isAi = true ORDER BY s.score DESC")
    List<Story> findAiStoriesOrderByScore();

    @Query(value = """
            SELECT s.* FROM stories s
            JOIN story_ai_tags t ON s.hn_id = t.hn_id
            WHERE t.is_ai = true
            ORDER BY s.score DESC
            LIMIT :limit
            """, nativeQuery = true)
    List<Story> findTopAiStories(@Param("limit") int limit);
}
