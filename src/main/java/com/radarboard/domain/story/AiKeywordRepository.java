package com.radarboard.domain.story;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AiKeywordRepository extends JpaRepository<AiKeyword, Long> {

    @Query("SELECT k FROM AiKeyword k WHERE k.isActive = true")
    List<AiKeyword> findAllActive();

    @Query("SELECT k.keyword FROM AiKeyword k WHERE k.isActive = true")
    List<String> findAllActiveKeywords();
}
