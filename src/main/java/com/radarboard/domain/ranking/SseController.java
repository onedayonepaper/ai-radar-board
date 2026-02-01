package com.radarboard.domain.ranking;

import com.radarboard.infrastructure.redis.RedisRankingRepository;
import com.radarboard.infrastructure.redis.RedisRankingRepository.BoardType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.time.Duration;

@RestController
@RequestMapping("/api/sse")
@RequiredArgsConstructor
@Slf4j
public class SseController {

    private final RedisRankingRepository rankingRepository;

    @GetMapping(value = "/boards/{board}", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<BoardVersionEvent>> streamBoardUpdates(
            @PathVariable String board) {

        BoardType boardType = parseBoardType(board);

        return Flux.interval(Duration.ofSeconds(1))
                .map(tick -> rankingRepository.getVersion(boardType))
                .distinctUntilChanged()
                .map(version -> ServerSentEvent.<BoardVersionEvent>builder()
                        .id(String.valueOf(version))
                        .event("version")
                        .data(new BoardVersionEvent(board, version))
                        .build())
                .doOnSubscribe(sub -> log.debug("SSE client connected for board: {}", board))
                .doOnCancel(() -> log.debug("SSE client disconnected from board: {}", board));
    }

    @GetMapping(value = "/heartbeat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> heartbeat() {
        return Flux.interval(Duration.ofSeconds(30))
                .map(tick -> ServerSentEvent.<String>builder()
                        .event("heartbeat")
                        .data("ping")
                        .build());
    }

    private BoardType parseBoardType(String name) {
        return switch (name.toUpperCase()) {
            case "AI_RISING_1H" -> BoardType.AI_RISING_1H;
            case "AI_RISING_24H" -> BoardType.AI_RISING_24H;
            default -> BoardType.AI_TOP;
        };
    }

    public record BoardVersionEvent(String board, long version) {}
}
