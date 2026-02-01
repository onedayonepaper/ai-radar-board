package com.radarboard.domain.bookmark;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BookmarkRepository extends JpaRepository<Bookmark, Long> {

    Optional<Bookmark> findByUserIdAndHnId(Long userId, Long hnId);

    boolean existsByUserIdAndHnId(Long userId, Long hnId);

    @Query("""
            SELECT b FROM Bookmark b
            WHERE b.user.id = :userId
            ORDER BY b.priority DESC, b.createdAt DESC
            """)
    Page<Bookmark> findByUserIdOrderByPriorityDescCreatedAtDesc(
            @Param("userId") Long userId, Pageable pageable);

    @Query("""
            SELECT b FROM Bookmark b
            WHERE b.user.id = :userId AND b.isRead = false
            ORDER BY b.priority DESC, b.createdAt DESC
            """)
    List<Bookmark> findUnreadByUserId(@Param("userId") Long userId);

    @Query("""
            SELECT b FROM Bookmark b
            WHERE b.user.id = :userId AND b.collection.id = :collectionId
            ORDER BY b.priority DESC, b.createdAt DESC
            """)
    List<Bookmark> findByUserIdAndCollectionId(
            @Param("userId") Long userId, @Param("collectionId") Long collectionId);

    @Query("SELECT COUNT(b) FROM Bookmark b WHERE b.user.id = :userId")
    long countByUserId(@Param("userId") Long userId);

    @Query("SELECT COUNT(b) FROM Bookmark b WHERE b.user.id = :userId AND b.isRead = false")
    long countUnreadByUserId(@Param("userId") Long userId);
}
