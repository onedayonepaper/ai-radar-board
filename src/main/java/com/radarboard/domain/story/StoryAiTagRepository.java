package com.radarboard.domain.story;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StoryAiTagRepository extends JpaRepository<StoryAiTag, Long> {

    Optional<StoryAiTag> findByHnId(Long hnId);

    boolean existsByHnId(Long hnId);

    @Query("SELECT t.hnId FROM StoryAiTag t WHERE t.isAi = true")
    List<Long> findAiTaggedHnIds();

    @Query("SELECT t FROM StoryAiTag t WHERE t.isAi = true ORDER BY t.matchScore DESC")
    List<StoryAiTag> findAllAiTags();

    @Query("SELECT t.hnId FROM StoryAiTag t WHERE t.hnId IN :hnIds")
    List<Long> findExistingTaggedIds(@Param("hnIds") List<Long> hnIds);
}
