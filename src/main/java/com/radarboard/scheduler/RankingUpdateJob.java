package com.radarboard.scheduler;

import com.radarboard.domain.ranking.RankingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class RankingUpdateJob {

    private final RankingService rankingService;

    @Scheduled(fixedDelay = 30000) // Every 30 seconds
    public void updateRankings() {
        log.debug("Starting ranking update job");
        try {
            rankingService.updateAllRankings();
            log.debug("Ranking update completed");
        } catch (Exception e) {
            log.error("Failed to update rankings", e);
        }
    }
}
