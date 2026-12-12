package com.archivemind.web;

import com.archivemind.service.AssetService;
import com.archivemind.service.DocumentService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/assets/{assetId}")
public class DocumentController {

    public record Correction(String text) {}

    private final DocumentService service;
    private final AssetService assetService;

    public DocumentController(DocumentService service, AssetService assetService) {
        this.service = service;
        this.assetService = assetService;
    }

    @GetMapping("/workspace")
    public Map<String, Object> workspace(@PathVariable Long assetId, Authentication auth) {
        assetService.getForRead(assetId, auth);
        return service.workspace(assetId);
    }

    @GetMapping("/ocr")
    public Map<String, Object> ocr(@PathVariable Long assetId, Authentication auth) {
        assetService.getForRead(assetId, auth);
        return service.latestOcr(assetId);
    }

    @PostMapping("/transcribe")
    @PreAuthorize("hasAnyRole('ADMIN','CURATOR','ARCHIVIST','RESEARCHER')")
    public Map<String, Object> transcribe(@PathVariable Long assetId,
                                          @RequestParam(required = false) String language,
                                          @RequestParam(required = false) String groundTruth,
                                          Authentication auth, HttpServletRequest http) {
        assetService.getForRead(assetId, auth);
        return service.transcribe(assetId, language, groundTruth, auth.getName(), http.getRemoteAddr());
    }

    @PostMapping("/handwriting")
    @PreAuthorize("hasAnyRole('ADMIN','CURATOR','ARCHIVIST','RESEARCHER')")
    public Map<String, Object> handwriting(@PathVariable Long assetId,
                                           Authentication auth, HttpServletRequest http) {
        assetService.getForRead(assetId, auth);
        return service.handwriting(assetId, auth.getName(), http.getRemoteAddr());
    }

    @PostMapping("/verify")
    @PreAuthorize("hasAnyRole('ADMIN','CURATOR','ARCHIVIST')")
    public Map<String, Object> verify(@PathVariable Long assetId, Authentication auth, HttpServletRequest http) {
        assetService.getForRead(assetId, auth);
        return service.verify(assetId, auth.getName(), http.getRemoteAddr());
    }

    @PostMapping("/summarize")
    public Map<String, Object> summarize(@PathVariable Long assetId, Authentication auth) {
        assetService.getForRead(assetId, auth);
        return service.summarize(assetId);
    }
}
