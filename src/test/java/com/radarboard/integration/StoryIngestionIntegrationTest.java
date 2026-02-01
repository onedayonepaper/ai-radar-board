package com.radarboard.integration;

import com.radarboard.domain.story.*;
import com.radarboard.infrastructure.redis.RedisRankingRepository;
import com.radarboard.infrastructure.redis.RedisRankingRepository.BoardType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("integration")
class StoryIngestionIntegrationTest {

    @Autowired
    private StoryRepository storyRepository;

    @Autowired
    private StoryAiTagRepository aiTagRepository;

    @Autowired
    private AiTaggingService aiTaggingService;

    @Autowired
    private RedisRankingRepository rankingRepository;

    @BeforeEach
    void setUp() {
        // Clean up test data - use unique IDs to avoid conflicts
    }

    @Test
    void shouldIngestStoryAndTagAsAi() {
        // Given: A story with AI-related content
        Long testHnId = 999900001L;

        // Clean up if exists
        aiTagRepository.findByHnId(testHnId).ifPresent(tag -> aiTagRepository.delete(tag));
        storyRepository.findById(testHnId).ifPresent(s -> storyRepository.delete(s));

        Story story = Story.builder()
                .hnId(testHnId)
                .type("story")
                .title("OpenAI releases GPT-5 with improved reasoning capabilities")
                .url("https://openai.com/blog/gpt-5")
                .byUser("testuser")
                .hnTime(LocalDateTime.now())
                .score(100)
                .descendants(50)
                .build();

        // When: Story is saved and tagged
        storyRepository.save(story);
        StoryAiTag tag = aiTaggingService.tagStory(story);

        // Then: Story should be tagged as AI
        assertThat(tag).isNotNull();
        assertThat(tag.getIsAi()).isTrue();
        assertThat(tag.getMatchScore()).isGreaterThanOrEqualTo(2);
        assertThat(tag.getMatchedKeywords()).containsAnyOf("openai", "gpt");

        // Cleanup
        aiTagRepository.delete(tag);
        storyRepository.delete(story);
    }

    @Test
    void shouldNotTagNonAiStory() {
        // Given: A non-AI story
        Long testHnId = 999900002L;

        // Clean up if exists
        aiTagRepository.findByHnId(testHnId).ifPresent(tag -> aiTagRepository.delete(tag));
        storyRepository.findById(testHnId).ifPresent(s -> storyRepository.delete(s));

        Story story = Story.builder()
                .hnId(testHnId)
                .type("story")
                .title("Best hiking trails in Colorado for summer 2024")
                .url("https://hiking.example.com/colorado")
                .byUser("hiker")
                .hnTime(LocalDateTime.now())
                .score(50)
                .descendants(20)
                .build();

        // When: Story is saved and tagged
        storyRepository.save(story);
        StoryAiTag tag = aiTaggingService.tagStory(story);

        // Then: Story should NOT be tagged as AI
        assertThat(tag).isNotNull();
        assertThat(tag.getIsAi()).isFalse();
        assertThat(tag.getMatchScore()).isLessThan(2);

        // Cleanup
        aiTagRepository.delete(tag);
        storyRepository.delete(story);
    }

    @Test
    void shouldUpdateRedisRanking() {
        // When: Ranking is updated
        Map<Long, Double> scores = Map.of(
                999800001L, 200.0,
                999800002L, 150.0,
                999800003L, 100.0
        );
        rankingRepository.updateRanking(BoardType.AI_TOP, scores);

        // Then: Rankings should be in correct order
        List<Long> topRanking = rankingRepository.getTopRanking(BoardType.AI_TOP, 10);
        assertThat(topRanking).hasSizeGreaterThanOrEqualTo(3);

        // Verify order (highest score first)
        int idx1 = topRanking.indexOf(999800001L);
        int idx2 = topRanking.indexOf(999800002L);
        int idx3 = topRanking.indexOf(999800003L);

        if (idx1 >= 0 && idx2 >= 0 && idx3 >= 0) {
            assertThat(idx1).isLessThan(idx2);
            assertThat(idx2).isLessThan(idx3);
        }
    }
}
