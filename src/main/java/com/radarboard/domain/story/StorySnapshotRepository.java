package com.radarboard.domain.story;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface StorySnapshotRepository extends JpaRepository<StorySnapshot, Long> {

    @Query("""
            SELECT ss FROM StorySnapshot ss
            WHERE ss.hnId = :hnId AND ss.bucketTs >= :since
            ORDER BY ss.bucketTs ASC
            """)
    List<StorySnapshot> findSnapshotsSince(@Param("hnId") Long hnId, @Param("since") LocalDateTime since);

    @Query("""
            SELECT ss FROM StorySnapshot ss
            WHERE ss.hnId = :hnId
            ORDER BY ss.bucketTs DESC
            LIMIT 1
            """)
    Optional<StorySnapshot> findLatestSnapshot(@Param("hnId") Long hnId);

    @Query("""
            SELECT ss FROM StorySnapshot ss
            WHERE ss.hnId = :hnId AND ss.bucketTs <= :targetTime
            ORDER BY ss.bucketTs DESC
            LIMIT 1
            """)
    Optional<StorySnapshot> findSnapshotAt(@Param("hnId") Long hnId, @Param("targetTime") LocalDateTime targetTime);

    boolean existsByHnIdAndBucketTs(Long hnId, LocalDateTime bucketTs);
}
