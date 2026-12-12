package com.archivemind.service;

import com.archivemind.ai.AiClient;
import com.archivemind.domain.Artifact;
import com.archivemind.domain.Enums;
import com.archivemind.domain.SearchIndexRecord;
import com.archivemind.repo.DigitalAssetRepository;
import com.archivemind.repo.SearchIndexRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.*;

@Service
public class SearchIndexService {

    private final SearchIndexRepository repo;
    private final AiClient ai;
    private final SemanticCacheService cache;
    private final ObjectMapper objectMapper;

    public SearchIndexService(SearchIndexRepository repo, AiClient ai,
                              SemanticCacheService cache, ObjectMapper objectMapper) {
        this.repo = repo;
        this.ai = ai;
        this.cache = cache;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void indexArtifact(Artifact a) {
        SearchIndexRecord record = repo.findByArtifactIdAndAssetIsNull(a.getId())
                .orElseGet(() -> {
                    SearchIndexRecord r = new SearchIndexRecord();
                    r.setArtifact(a);
                    r.setKind(Enums.SearchKind.ARTIFACT);
                    return r;
                });
        if (a.getCollection() != null) record.setCollection(a.getCollection());
        record.setTitle(a.getTitle());
        record.setLanguageCode(a.getLanguageCode());
        String body = String.join("\n", nonNull(
                a.getDescription(),
                a.getArtifactType() == null ? null : a.getArtifactType().name(),
                a.getPeriodLabel(), a.getOriginPlace(), a.getCulture(),
                a.getMaterials(), a.getCollection() == null ? null : a.getCollection().getName()));
        record.setBody(body);
        record.setTokens(tokens(record.getTitle() + " " + body));
        record.setEmbedding(embeddingFor(record.getTitle() + " " + body));
        record.setIndexedAt(Instant.now());
        repo.save(record);
    }

    @Transactional
    public void indexDocument(String title, String body, String languageCode,
                              Artifact artifact, com.archivemind.domain.DigitalAsset asset) {
        SearchIndexRecord record = asset != null
                ? repo.findByAssetId(asset.getId()).orElseGet(() -> {
                    SearchIndexRecord r = new SearchIndexRecord();
                    r.setAsset(asset);
                    r.setKind(Enums.SearchKind.DOCUMENT);
                    return r;
                })
                : new SearchIndexRecord();
        record.setArtifact(artifact);
        if (artifact != null) record.setCollection(artifact.getCollection());
        record.setTitle(title);
        record.setBody(body);
        record.setLanguageCode(languageCode);
        record.setTokens(tokens(title + " " + body));
        record.setEmbedding(embeddingFor(title + " " + body));
        record.setIndexedAt(Instant.now());
        repo.save(record);
    }

    public String embeddingFor(String text) {
        String key = "emb:" + sha256(text);
        String cached = cache.get(key);
        if (cached != null) return cached;
        Map<String, Object> res = ai.embed(text);
        Object embedding = res.get("embedding");
        if (embedding == null) {
            return null;
        }
        try {
            String json = objectMapper.writeValueAsString(embedding);
            cache.put(key, json);
            return json;
        } catch (Exception e) {
            return null;
        }
    }

    public double[] parseEmbedding(String json) {
        if (json == null || json.isBlank()) return new double[0];
        try {
            return objectMapper.readValue(json, double[].class);
        } catch (Exception e) {
            return new double[0];
        }
    }

    public static double cosine(double[] a, double[] b) {
        int n = Math.min(a.length, b.length);
        if (n == 0) return 0;
        double dot = 0, na = 0, nb = 0;
        for (int i = 0; i < n; i++) {
            dot += a[i] * b[i];
            na += a[i] * a[i];
            nb += b[i] * b[i];
        }
        if (na == 0 || nb == 0) return 0;
        return dot / (Math.sqrt(na) * Math.sqrt(nb));
    }

    public static String tokens(String text) {
        if (text == null) return "";
        return text.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
    }

    private static List<String> nonNull(String... values) {
        List<String> list = new ArrayList<>();
        for (String v : values) if (v != null && !v.isBlank()) list.add(v);
        return list;
    }

    private static String sha256(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            return Integer.toHexString(text.hashCode());
        }
    }
}
