package com.radarboard.domain.ranking;

import com.radarboard.domain.ranking.RankingService.BoardInfo;
import com.radarboard.domain.ranking.RankingService.BoardResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/boards")
@RequiredArgsConstructor
public class BoardController {

    private final RankingService rankingService;

    @GetMapping
    public ResponseEntity<List<BoardInfo>> getBoards() {
        return ResponseEntity.ok(rankingService.getAvailableBoards());
    }

    @GetMapping("/{board}")
    public ResponseEntity<BoardResponse> getBoard(
            @PathVariable String board,
            @RequestParam(defaultValue = "30") int limit) {

        if (limit < 1 || limit > 100) {
            limit = 30;
        }

        BoardResponse response = rankingService.getBoard(board, limit);
        return ResponseEntity.ok(response);
    }
}
