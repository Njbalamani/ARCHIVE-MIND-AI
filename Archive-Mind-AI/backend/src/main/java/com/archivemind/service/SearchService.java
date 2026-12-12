package com.archivemind.service;

import com.archivemind.ai.AiClient;
import com.archivemind.domain.Artifact;
import com.archivemind.domain.SearchIndexRecord;
import com.archivemind.repo.SearchIndexRepository;
import com.archivemind.web.Mapper;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class SearchService {

    private final SearchIndexRepository repo;
    private final AccessService access;
    private final AiClient ai;
    private final SearchIndexService indexService;

    public SearchService(SearchIndexRepository repo, AccessService access,
                         AiClient ai, SearchIndexService indexService) {
        this.repo = repo;
        this.access = access;
        this.ai = ai;
        this.indexService = indexService;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> fullText(String q, Authentication auth) {
        if (q == null || q.isBlank()) return List.of();
        List<Map<String, Object>> out = new ArrayList<>();
        for (SearchIndexRecord r : repo.fullText(q)) {
            if (!visible(r, auth)) continue;
            double score = r.getTitle() != null && r.getTitle().toLowerCase().contains(q.toLowerCase()) ? 1.0 : 0.6;
            out.add(Mapper.searchResult(r, score));
        }
        out.sort(Comparator.comparingDouble((Map<String, Object> m) -> (double) m.get("score")).reversed());
        return out.stream().limit(50).toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> semantic(String q, Authentication auth) {
        Map<String, Object> result = new LinkedHashMap<>();
        if (q == null || q.isBlank()) {
            result.put("query", q);
            result.put("results", List.of());
            result.put("engine", "none");
            return result;
        }
        Map<String, Object> embedResponse = ai.embed(q);
        Object vector = embedResponse.get("embedding");
        if (!(vector instanceof List<?> list) || list.isEmpty()) {
            result.put("query", q);
            result.put("results", fullText(q, auth));
            result.put("engine", "fulltext-fallback");
            result.put("warning", String.valueOf(embedResponse.getOrDefault("warning",
                    "Semantic engine unavailable; returned full-text results")));
            return result;
        }
        double[] query = toArray(list);
        List<Map<String, Object>> scored = new ArrayList<>();
        List<SearchIndexRecord> candidates = repo.findByArtifactIdIsNotNull();
        int considered = 0;
        for (SearchIndexRecord r : candidates) {
            if (!visible(r, auth)) continue;
            double[] emb = indexService.parseEmbedding(r.getEmbedding());
            if (emb.length == 0) continue;
            considered++;
            scored.add(Mapper.searchResult(r, SearchIndexService.cosine(query, emb)));
        }
        scored.sort(Comparator.comparingDouble((Map<String, Object> m) -> (double) m.get("score")).reversed());
        result.put("query", q);
        result.put("engine", "hashing-baseline-embeddings");
        result.put("modelVersion", embedResponse.get("model_version"));
        result.put("considered", considered);
        result.put("results", scored.stream().limit(50).toList());
        return result;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> similarToArtifact(Long artifactId, Authentication auth) {
        SearchIndexRecord source = repo.findByArtifactIdAndAssetIsNull(artifactId).orElse(null);
        Map<String, Object> result = new LinkedHashMap<>();
        if (source == null) {
            result.put("artifactId", artifactId);
            result.put("results", List.of());
            result.put("warning", "Artifact is not indexed");
            return result;
        }
        double[] emb = indexService.parseEmbedding(source.getEmbedding());
        if (emb.length == 0) {
            result.put("artifactId", artifactId);
            result.put("results", List.of());
            result.put("warning", "No embedding available for this artifact");
            return result;
        }
        List<Map<String, Object>> scored = new ArrayList<>();
        for (SearchIndexRecord r : repo.findByArtifactIdIsNotNull()) {
            if (r.getId().equals(source.getId())) continue;
            if (!visible(r, auth)) continue;
            double[] other = indexService.parseEmbedding(r.getEmbedding());
            if (other.length == 0) continue;
            scored.add(Mapper.searchResult(r, SearchIndexService.cosine(emb, other)));
        }
        scored.sort(Comparator.comparingDouble((Map<String, Object> m) -> (double) m.get("score")).reversed());
        result.put("artifactId", artifactId);
        result.put("engine", "hashing-baseline-embeddings");
        result.put("results", scored.stream().limit(20).toList());
        return result;
    }

    private boolean visible(SearchIndexRecord r, Authentication auth) {
        Artifact a = r.getArtifact();
        return a == null || access.canView(a, auth);
    }

    private static double[] toArray(List<?> list) {
        double[] arr = new double[list.size()];
        for (int i = 0; i < list.size(); i++) {
            arr[i] = ((Number) list.get(i)).doubleValue();
        }
        return arr;
    }
}
