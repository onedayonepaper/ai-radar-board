package com.radarboard.domain.story;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AiTaggingService {

    private final StoryRepository storyRepository;
    private final StoryAiTagRepository aiTagRepository;
    private final AiKeywordRepository keywordRepository;

    private Map<String, Integer> keywordWeights = new ConcurrentHashMap<>();
    private Pattern keywordPattern;

    private static final int AI_THRESHOLD = 2;

    @PostConstruct
    public void init() {
        refreshKeywords();
    }

    public void refreshKeywords() {
        List<AiKeyword> keywords = keywordRepository.findAllActive();
        keywordWeights.clear();

        for (AiKeyword kw : keywords) {
            keywordWeights.put(kw.getKeyword().toLowerCase(), kw.getWeight());
        }

        if (!keywordWeights.isEmpty()) {
            String patternStr = keywordWeights.keySet().stream()
                    .map(Pattern::quote)
                    .collect(Collectors.joining("|", "(?i)\\b(", ")\\b"));
            keywordPattern = Pattern.compile(patternStr);
        }

        log.info("Loaded {} AI keywords", keywordWeights.size());
    }

    @Transactional
    public void tagUntaggedStories() {
        List<Story> allStories = storyRepository.findAll();
        List<Long> taggedIds = aiTagRepository.findExistingTaggedIds(
                allStories.stream().map(Story::getHnId).toList()
        );

        Set<Long> taggedSet = new HashSet<>(taggedIds);
        List<Story> untaggedStories = allStories.stream()
                .filter(s -> !taggedSet.contains(s.getHnId()))
                .toList();

        if (untaggedStories.isEmpty()) {
            return;
        }

        log.info("Tagging {} untagged stories", untaggedStories.size());

        for (Story story : untaggedStories) {
            try {
                tagStory(story);
            } catch (Exception e) {
                log.warn("Failed to tag story {}: {}", story.getHnId(), e.getMessage());
            }
        }
    }

    @Transactional
    public StoryAiTag tagStory(Story story) {
        if (aiTagRepository.existsByHnId(story.getHnId())) {
            return aiTagRepository.findByHnId(story.getHnId()).orElse(null);
        }

        MatchResult result = analyzeText(story);

        StoryAiTag tag = StoryAiTag.builder()
                .hnId(story.getHnId())
                .isAi(result.score >= AI_THRESHOLD)
                .matchScore(result.score)
                .matchedKeywords(result.matchedKeywords)
                .build();

        return aiTagRepository.save(tag);
    }

    public MatchResult analyzeText(Story story) {
        if (keywordPattern == null || keywordWeights.isEmpty()) {
            return new MatchResult(0, List.of());
        }

        String text = buildSearchText(story);
        if (text.isBlank()) {
            return new MatchResult(0, List.of());
        }

        Map<String, Integer> matches = new LinkedHashMap<>();
        var matcher = keywordPattern.matcher(text);

        while (matcher.find()) {
            String matched = matcher.group(1).toLowerCase();
            if (!matches.containsKey(matched)) {
                matches.put(matched, keywordWeights.getOrDefault(matched, 1));
            }
        }

        int totalScore = matches.values().stream().mapToInt(Integer::intValue).sum();
        List<String> matchedKeywords = new ArrayList<>(matches.keySet());

        return new MatchResult(totalScore, matchedKeywords);
    }

    private String buildSearchText(Story story) {
        StringBuilder sb = new StringBuilder();

        if (story.getTitle() != null) {
            sb.append(story.getTitle()).append(" ");
        }

        if (story.getUrl() != null) {
            // Extract domain and path for additional matching
            String url = story.getUrl().toLowerCase()
                    .replaceAll("https?://", "")
                    .replaceAll("[/\\-_.]", " ");
            sb.append(url);
        }

        return sb.toString().toLowerCase();
    }

    public record MatchResult(int score, List<String> matchedKeywords) {}
}
