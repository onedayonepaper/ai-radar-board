package com.radarboard.infrastructure.redis;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
@Slf4j
public class RedisRankingRepository {

    private final StringRedisTemplate redisTemplate;

    private static final String RANK_PREFIX = "rank:";
    private static final String VERSION_PREFIX = "rank:ver:";

    public enum BoardType {
        AI_TOP("ai:top"),
        AI_RISING_1H("ai:rising:1h"),
        AI_RISING_24H("ai:rising:24h");

        private final String key;

        BoardType(String key) {
            this.key = key;
        }

        public String getKey() {
            return key;
        }

        public String getRankKey() {
            return RANK_PREFIX + key;
        }

        public String getVersionKey() {
            return VERSION_PREFIX + key;
        }
    }

    public void updateRanking(BoardType board, Map<Long, Double> scores) {
        String rankKey = board.getRankKey();
        ZSetOperations<String, String> zSetOps = redisTemplate.opsForZSet();

        // Clear existing rankings
        redisTemplate.delete(rankKey);

        // Add new rankings
        Set<ZSetOperations.TypedTuple<String>> tuples = scores.entrySet().stream()
                .map(e -> ZSetOperations.TypedTuple.of(e.getKey().toString(), e.getValue()))
                .collect(Collectors.toSet());

        if (!tuples.isEmpty()) {
            zSetOps.add(rankKey, tuples);
        }

        // Update version
        incrementVersion(board);

        log.debug("Updated {} with {} items", board.getKey(), scores.size());
    }

    public void addToRanking(BoardType board, Long hnId, double score) {
        redisTemplate.opsForZSet().add(board.getRankKey(), hnId.toString(), score);
    }

    public List<Long> getTopRanking(BoardType board, int limit) {
        Set<String> members = redisTemplate.opsForZSet()
                .reverseRange(board.getRankKey(), 0, limit - 1);

        if (members == null || members.isEmpty()) {
            return List.of();
        }

        return members.stream()
                .map(Long::parseLong)
                .collect(Collectors.toList());
    }

    public List<RankedItem> getTopRankingWithScores(BoardType board, int limit) {
        Set<ZSetOperations.TypedTuple<String>> tuples = redisTemplate.opsForZSet()
                .reverseRangeWithScores(board.getRankKey(), 0, limit - 1);

        if (tuples == null || tuples.isEmpty()) {
            return List.of();
        }

        List<RankedItem> result = new ArrayList<>();
        int rank = 1;
        for (var tuple : tuples) {
            if (tuple.getValue() != null && tuple.getScore() != null) {
                result.add(new RankedItem(
                        Long.parseLong(tuple.getValue()),
                        tuple.getScore(),
                        rank++
                ));
            }
        }

        return result;
    }

    public Long getRank(BoardType board, Long hnId) {
        Long rank = redisTemplate.opsForZSet().reverseRank(board.getRankKey(), hnId.toString());
        return rank != null ? rank + 1 : null;
    }

    public Double getScore(BoardType board, Long hnId) {
        return redisTemplate.opsForZSet().score(board.getRankKey(), hnId.toString());
    }

    public long getVersion(BoardType board) {
        String version = redisTemplate.opsForValue().get(board.getVersionKey());
        return version != null ? Long.parseLong(version) : 0;
    }

    public void incrementVersion(BoardType board) {
        redisTemplate.opsForValue().increment(board.getVersionKey());
    }

    public long getTotalCount(BoardType board) {
        Long size = redisTemplate.opsForZSet().size(board.getRankKey());
        return size != null ? size : 0;
    }

    public record RankedItem(Long hnId, Double score, int rank) {}
}
