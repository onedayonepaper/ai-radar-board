package com.radarboard.domain.ranking;

import com.radarboard.domain.story.*;
import com.radarboard.infrastructure.redis.RedisRankingRepository;
import com.radarboard.infrastructure.redis.RedisRankingRepository.BoardType;
import com.radarboard.infrastructure.redis.RedisRankingRepository.RankedItem;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class RankingService {

    private final StoryRepository storyRepository;
    private final StorySnapshotRepository snapshotRepository;
    private final StoryAiTagRepository aiTagRepository;
    private final RedisRankingRepository rankingRepository;

    public void updateAllRankings() {
        updateTopRanking();
        updateRisingRanking(Duration.ofHours(1), BoardType.AI_RISING_1H);
        updateRisingRanking(Duration.ofHours(24), BoardType.AI_RISING_24H);
    }

    public void updateTopRanking() {
        List<Long> aiHnIds = aiTagRepository.findAiTaggedHnIds();
        if (aiHnIds.isEmpty()) {
            log.debug("No AI stories to rank");
            return;
        }

        List<Story> stories = storyRepository.findAllById(aiHnIds);
        Map<Long, Double> scores = new HashMap<>();

        for (Story story : stories) {
            double score = story.getScore() != null ? story.getScore() : 0;
            scores.put(story.getHnId(), score);
        }

        rankingRepository.updateRanking(BoardType.AI_TOP, scores);
        log.info("Updated AI_TOP ranking with {} stories", scores.size());
    }

    public void updateRisingRanking(Duration period, BoardType boardType) {
        List<Long> aiHnIds = aiTagRepository.findAiTaggedHnIds();
        if (aiHnIds.isEmpty()) {
            return;
        }

        List<Story> stories = storyRepository.findAllById(aiHnIds);
        LocalDateTime since = LocalDateTime.now().minus(period);
        Map<Long, Double> trendScores = new HashMap<>();

        for (Story story : stories) {
            double trendScore = calculateTrendScore(story, since);
            if (trendScore > 0) {
                trendScores.put(story.getHnId(), trendScore);
            }
        }

        rankingRepository.updateRanking(boardType, trendScores);
        log.info("Updated {} ranking with {} stories", boardType.getKey(), trendScores.size());
    }

    private double calculateTrendScore(Story story, LocalDateTime since) {
        int currentScore = story.getScore() != null ? story.getScore() : 0;
        int currentComments = story.getDescendants() != null ? story.getDescendants() : 0;

        Optional<StorySnapshot> oldSnapshot = snapshotRepository.findSnapshotAt(story.getHnId(), since);

        int oldScore = 0;
        int oldComments = 0;

        if (oldSnapshot.isPresent()) {
            oldScore = oldSnapshot.get().getScore() != null ? oldSnapshot.get().getScore() : 0;
            oldComments = oldSnapshot.get().getDescendants() != null ? oldSnapshot.get().getDescendants() : 0;
        }

        int deltaScore = currentScore - oldScore;
        int deltaComments = currentComments - oldComments;

        // Rising score = Δscore*3 + Δcomments*2 + recency_bonus
        double trendScore = deltaScore * 3.0 + deltaComments * 2.0;

        // Add recency bonus for newer stories
        if (story.getHnTime() != null) {
            long hoursOld = Duration.between(story.getHnTime(), LocalDateTime.now()).toHours();
            if (hoursOld < 24) {
                trendScore += (24 - hoursOld) * 0.5;
            }
        }

        return Math.max(0, trendScore);
    }

    public BoardResponse getBoard(String boardName, int limit) {
        BoardType boardType = parseBoardType(boardName);
        List<RankedItem> rankedItems = rankingRepository.getTopRankingWithScores(boardType, limit);

        if (rankedItems.isEmpty()) {
            return new BoardResponse(boardName, List.of(), 0, 0);
        }

        List<Long> hnIds = rankedItems.stream().map(RankedItem::hnId).toList();
        Map<Long, Story> storiesMap = storyRepository.findAllById(hnIds).stream()
                .collect(Collectors.toMap(Story::getHnId, s -> s));

        List<BoardItem> items = rankedItems.stream()
                .map(ri -> {
                    Story story = storiesMap.get(ri.hnId());
                    if (story == null) {
                        return null;
                    }
                    return new BoardItem(
                            story.getHnId(),
                            story.getTitle(),
                            story.getUrl(),
                            story.getByUser(),
                            story.getScore(),
                            story.getDescendants(),
                            story.getHnTime(),
                            ri.score(),
                            ri.rank()
                    );
                })
                .filter(Objects::nonNull)
                .toList();

        long version = rankingRepository.getVersion(boardType);
        long total = rankingRepository.getTotalCount(boardType);

        return new BoardResponse(boardName, items, version, total);
    }

    public List<BoardInfo> getAvailableBoards() {
        return List.of(
                new BoardInfo("AI_TOP", "Top AI Stories", "Stories ranked by current score"),
                new BoardInfo("AI_RISING_1H", "Rising (1h)", "Stories with highest growth in the last hour"),
                new BoardInfo("AI_RISING_24H", "Rising (24h)", "Stories with highest growth in the last 24 hours")
        );
    }

    private BoardType parseBoardType(String name) {
        return switch (name.toUpperCase()) {
            case "AI_RISING_1H" -> BoardType.AI_RISING_1H;
            case "AI_RISING_24H" -> BoardType.AI_RISING_24H;
            default -> BoardType.AI_TOP;
        };
    }

    public record BoardResponse(
            String board,
            List<BoardItem> items,
            long version,
            long total
    ) {}

    public record BoardItem(
            Long hnId,
            String title,
            String url,
            String author,
            Integer score,
            Integer comments,
            LocalDateTime hnTime,
            Double trendScore,
            int rank
    ) {}

    public record BoardInfo(
            String name,
            String displayName,
            String description
    ) {}
}
