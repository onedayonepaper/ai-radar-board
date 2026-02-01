package com.radarboard.domain.bookmark;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CollectionRepository extends JpaRepository<Collection, Long> {

    List<Collection> findByUserIdOrderByCreatedAtDesc(Long userId);

    @Query("SELECT c FROM Collection c WHERE c.user.id = :userId AND c.isDefault = true")
    Optional<Collection> findDefaultCollection(@Param("userId") Long userId);

    boolean existsByUserIdAndName(Long userId, String name);

    Optional<Collection> findByIdAndUserId(Long id, Long userId);
}
