package com.radarboard.domain.bookmark;

import com.radarboard.domain.story.Story;
import com.radarboard.domain.story.StoryRepository;
import com.radarboard.domain.user.User;
import com.radarboard.domain.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookmarkService {

    private final BookmarkRepository bookmarkRepository;
    private final CollectionRepository collectionRepository;
    private final StoryRepository storyRepository;
    private final UserRepository userRepository;

    @Transactional
    public BookmarkDto createBookmark(Long userId, CreateBookmarkRequest request) {
        if (bookmarkRepository.existsByUserIdAndHnId(userId, request.hnId())) {
            throw new BookmarkException("Story already bookmarked");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BookmarkException("User not found"));

        Story story = storyRepository.findById(request.hnId())
                .orElseThrow(() -> new BookmarkException("Story not found"));

        Collection collection = null;
        if (request.collectionId() != null) {
            collection = collectionRepository.findByIdAndUserId(request.collectionId(), userId)
                    .orElseThrow(() -> new BookmarkException("Collection not found"));
        }

        Bookmark bookmark = Bookmark.builder()
                .user(user)
                .hnId(request.hnId())
                .collection(collection)
                .note(request.note())
                .priority(request.priority() != null ? request.priority() : 0)
                .build();

        bookmark = bookmarkRepository.save(bookmark);
        log.info("Bookmark created: userId={}, hnId={}", userId, request.hnId());

        return toDto(bookmark, story);
    }

    @Transactional
    public void deleteBookmark(Long userId, Long hnId) {
        Bookmark bookmark = bookmarkRepository.findByUserIdAndHnId(userId, hnId)
                .orElseThrow(() -> new BookmarkException("Bookmark not found"));

        bookmarkRepository.delete(bookmark);
        log.info("Bookmark deleted: userId={}, hnId={}", userId, hnId);
    }

    @Transactional
    public BookmarkDto updateBookmark(Long userId, Long hnId, UpdateBookmarkRequest request) {
        Bookmark bookmark = bookmarkRepository.findByUserIdAndHnId(userId, hnId)
                .orElseThrow(() -> new BookmarkException("Bookmark not found"));

        if (request.note() != null) {
            bookmark.setNote(request.note());
        }
        if (request.isRead() != null) {
            bookmark.setIsRead(request.isRead());
        }
        if (request.priority() != null) {
            bookmark.setPriority(request.priority());
        }
        if (request.collectionId() != null) {
            Collection collection = collectionRepository.findByIdAndUserId(request.collectionId(), userId)
                    .orElseThrow(() -> new BookmarkException("Collection not found"));
            bookmark.setCollection(collection);
        }

        bookmark = bookmarkRepository.save(bookmark);
        Story story = storyRepository.findById(hnId).orElse(null);

        return toDto(bookmark, story);
    }

    public BookmarkListResponse getBookmarks(Long userId, int page, int size) {
        Page<Bookmark> bookmarkPage = bookmarkRepository
                .findByUserIdOrderByPriorityDescCreatedAtDesc(userId, PageRequest.of(page, size));

        List<Long> hnIds = bookmarkPage.getContent().stream()
                .map(Bookmark::getHnId)
                .toList();

        Map<Long, Story> storiesMap = storyRepository.findAllById(hnIds).stream()
                .collect(Collectors.toMap(Story::getHnId, s -> s));

        List<BookmarkDto> items = bookmarkPage.getContent().stream()
                .map(b -> toDto(b, storiesMap.get(b.getHnId())))
                .toList();

        return new BookmarkListResponse(
                items,
                bookmarkPage.getNumber(),
                bookmarkPage.getTotalPages(),
                bookmarkPage.getTotalElements()
        );
    }

    public List<BookmarkDto> getUnreadBookmarks(Long userId) {
        List<Bookmark> bookmarks = bookmarkRepository.findUnreadByUserId(userId);

        List<Long> hnIds = bookmarks.stream().map(Bookmark::getHnId).toList();
        Map<Long, Story> storiesMap = storyRepository.findAllById(hnIds).stream()
                .collect(Collectors.toMap(Story::getHnId, s -> s));

        return bookmarks.stream()
                .map(b -> toDto(b, storiesMap.get(b.getHnId())))
                .toList();
    }

    @Transactional
    public CollectionDto createCollection(Long userId, CreateCollectionRequest request) {
        if (collectionRepository.existsByUserIdAndName(userId, request.name())) {
            throw new BookmarkException("Collection with this name already exists");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BookmarkException("User not found"));

        Collection collection = Collection.builder()
                .user(user)
                .name(request.name())
                .description(request.description())
                .isDefault(false)
                .build();

        collection = collectionRepository.save(collection);
        return toDto(collection);
    }

    public List<CollectionDto> getCollections(Long userId) {
        return collectionRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public void deleteCollection(Long userId, Long collectionId) {
        Collection collection = collectionRepository.findByIdAndUserId(collectionId, userId)
                .orElseThrow(() -> new BookmarkException("Collection not found"));

        collectionRepository.delete(collection);
    }

    private BookmarkDto toDto(Bookmark bookmark, Story story) {
        return new BookmarkDto(
                bookmark.getId(),
                bookmark.getHnId(),
                story != null ? story.getTitle() : null,
                story != null ? story.getUrl() : null,
                story != null ? story.getScore() : null,
                story != null ? story.getDescendants() : null,
                bookmark.getNote(),
                bookmark.getIsRead(),
                bookmark.getPriority(),
                bookmark.getCollection() != null ? bookmark.getCollection().getId() : null,
                bookmark.getCollection() != null ? bookmark.getCollection().getName() : null,
                bookmark.getCreatedAt()
        );
    }

    private CollectionDto toDto(Collection collection) {
        return new CollectionDto(
                collection.getId(),
                collection.getName(),
                collection.getDescription(),
                collection.getIsDefault(),
                collection.getCreatedAt()
        );
    }

    public record CreateBookmarkRequest(Long hnId, Long collectionId, String note, Integer priority) {}
    public record UpdateBookmarkRequest(String note, Boolean isRead, Integer priority, Long collectionId) {}
    public record CreateCollectionRequest(String name, String description) {}

    public record BookmarkDto(
            Long id,
            Long hnId,
            String title,
            String url,
            Integer score,
            Integer comments,
            String note,
            Boolean isRead,
            Integer priority,
            Long collectionId,
            String collectionName,
            java.time.LocalDateTime createdAt
    ) {}

    public record CollectionDto(
            Long id,
            String name,
            String description,
            Boolean isDefault,
            java.time.LocalDateTime createdAt
    ) {}

    public record BookmarkListResponse(
            List<BookmarkDto> items,
            int page,
            int totalPages,
            long totalItems
    ) {}

    public static class BookmarkException extends RuntimeException {
        public BookmarkException(String message) {
            super(message);
        }
    }
}
