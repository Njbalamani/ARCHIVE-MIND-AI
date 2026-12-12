package com.archivemind.web;

import com.archivemind.ai.AiClient;
import com.archivemind.repo.LanguageRepository;
import com.archivemind.service.SemanticCacheService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class SystemController {

    private final AiClient ai;
    private final SemanticCacheService cache;
    private final LanguageRepository languageRepo;

    public SystemController(AiClient ai, SemanticCacheService cache, LanguageRepository languageRepo) {
        this.ai = ai;
        this.cache = cache;
        this.languageRepo = languageRepo;
    }

    @GetMapping("/system/health")
    public Map<String, Object> health() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("status", "UP");
        out.put("service", "archivemind-backend");
        out.put("timestamp", Instant.now());
        out.put("ai", ai.health());
        out.put("cache", cache.backend());
        return out;
    }

    @GetMapping("/system/ai-health")
    public Map<String, Object> aiHealth() {
        return ai.health();
    }

    @GetMapping("/system/info")
    public Map<String, Object> info() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("name", "ArchiveMind AI");
        out.put("version", "1.0.0");
        out.put("java", System.getProperty("java.version"));
        out.put("profile", System.getProperty("spring.profiles.active", "local"));
        out.put("timestamp", Instant.now());
        return out;
    }

    @GetMapping("/languages")
    public List<Map<String, Object>> languages() {
        return languageRepo.findAllByOrderByNameAsc().stream().map(l -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", l.getId());
            m.put("code", l.getCode());
            m.put("name", l.getName());
            m.put("script", l.getScript());
            m.put("rtl", l.isRtl());
            m.put("notes", l.getNotes());
            return m;
        }).toList();
    }
}
