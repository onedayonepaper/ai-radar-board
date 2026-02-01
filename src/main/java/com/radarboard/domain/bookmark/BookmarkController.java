package com.radarboard.domain.bookmark;

import com.radarboard.domain.bookmark.BookmarkService.*;
import com.radarboard.infrastructure.security.RateLimitService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class BookmarkController {

    private final BookmarkService bookmarkService;
    private final RateLimitService rateLimitService;

    @PostMapping("/bookmarks")
    public ResponseEntity<?> createBookmark(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody CreateBookmarkDto request) {

        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ErrorResponse("Not authenticated"));
        }

        if (!rateLimitService.isBookmarkAllowed(userId)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(new ErrorResponse("Rate limit exceeded"));
        }

        try {
            BookmarkDto bookmark = bookmarkService.createBookmark(
                    userId,
                    new CreateBookmarkRequest(request.hnId(), request.collectionId(), request.note(), request.priority())
            );
            return ResponseEntity.status(HttpStatus.CREATED).body(bookmark);
        } catch (BookmarkException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        }
    }

    @DeleteMapping("/bookmarks/{hnId}")
    public ResponseEntity<?> deleteBookmark(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long hnId) {

        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ErrorResponse("Not authenticated"));
        }

        try {
            bookmarkService.deleteBookmark(userId, hnId);
            return ResponseEntity.noContent().build();
        } catch (BookmarkException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ErrorResponse(e.getMessage()));
        }
    }

    @PatchMapping("/bookmarks/{hnId}")
    public ResponseEntity<?> updateBookmark(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long hnId,
            @RequestBody UpdateBookmarkDto request) {

        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ErrorResponse("Not authenticated"));
        }

        try {
            BookmarkDto bookmark = bookmarkService.updateBookmark(
                    userId, hnId,
                    new UpdateBookmarkRequest(request.note(), request.isRead(), request.priority(), request.collectionId())
            );
            return ResponseEntity.ok(bookmark);
        } catch (BookmarkException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ErrorResponse(e.getMessage()));
        }
    }

    @GetMapping("/bookmarks")
    public ResponseEntity<?> getBookmarks(
            @AuthenticationPrincipal Long userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ErrorResponse("Not authenticated"));
        }

        BookmarkListResponse response = bookmarkService.getBookmarks(userId, page, Math.min(size, 100));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/bookmarks/unread")
    public ResponseEntity<?> getUnreadBookmarks(@AuthenticationPrincipal Long userId) {
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ErrorResponse("Not authenticated"));
        }

        List<BookmarkDto> bookmarks = bookmarkService.getUnreadBookmarks(userId);
        return ResponseEntity.ok(bookmarks);
    }

    @PostMapping("/collections")
    public ResponseEntity<?> createCollection(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody CreateCollectionDto request) {

        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ErrorResponse("Not authenticated"));
        }

        try {
            CollectionDto collection = bookmarkService.createCollection(
                    userId,
                    new CreateCollectionRequest(request.name(), request.description())
            );
            return ResponseEntity.status(HttpStatus.CREATED).body(collection);
        } catch (BookmarkException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        }
    }

    @GetMapping("/collections")
    public ResponseEntity<?> getCollections(@AuthenticationPrincipal Long userId) {
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ErrorResponse("Not authenticated"));
        }

        List<CollectionDto> collections = bookmarkService.getCollections(userId);
        return ResponseEntity.ok(collections);
    }

    @DeleteMapping("/collections/{collectionId}")
    public ResponseEntity<?> deleteCollection(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long collectionId) {

        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ErrorResponse("Not authenticated"));
        }

        try {
            bookmarkService.deleteCollection(userId, collectionId);
            return ResponseEntity.noContent().build();
        } catch (BookmarkException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ErrorResponse(e.getMessage()));
        }
    }

    public record CreateBookmarkDto(
            @NotNull Long hnId,
            Long collectionId,
            String note,
            Integer priority
    ) {}

    public record UpdateBookmarkDto(
            String note,
            Boolean isRead,
            Integer priority,
            Long collectionId
    ) {}

    public record CreateCollectionDto(
            @NotNull String name,
            String description
    ) {}

    public record ErrorResponse(String error) {}
}
