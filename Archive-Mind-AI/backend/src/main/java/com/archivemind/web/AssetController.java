package com.archivemind.web;

import com.archivemind.domain.DigitalAsset;
import com.archivemind.domain.Enums;
import com.archivemind.domain.IntegrityCheck;
import com.archivemind.service.AssetService;
import com.archivemind.service.AuditService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class AssetController {

    private final AssetService service;
    private final AuditService audit;

    public AssetController(AssetService service, AuditService audit) {
        this.service = service;
        this.audit = audit;
    }

    @PostMapping("/artifacts/{artifactId}/assets")
    @PreAuthorize("hasAnyRole('ADMIN','CURATOR','ARCHIVIST')")
    public Map<String, Object> upload(@PathVariable Long artifactId,
                                      @RequestParam("file") MultipartFile file,
                                      @RequestParam(value = "kind", required = false) String kind,
                                      Authentication auth, HttpServletRequest http) {
        Enums.AssetKind assetKind = null;
        if (kind != null && !kind.isBlank()) {
            try {
                assetKind = Enums.AssetKind.valueOf(kind.toUpperCase());
            } catch (IllegalArgumentException ignored) {
            }
        }
        DigitalAsset asset = service.upload(artifactId, file, assetKind, auth.getName(), http.getRemoteAddr());
        return Mapper.asset(asset);
    }

    @GetMapping("/assets/{id}")
    public Map<String, Object> get(@PathVariable Long id, Authentication auth) {
        return Mapper.asset(service.getForRead(id, auth));
    }

    @GetMapping("/assets/{id}/download")
    public ResponseEntity<org.springframework.core.io.Resource> download(@PathVariable Long id,
                                                                        Authentication auth,
                                                                        HttpServletRequest http) {
        AssetService.Download d = service.download(id, auth);
        audit.log(auth.getName(), "DOWNLOAD_ASSET", "DigitalAsset", id, d.filename(), http.getRemoteAddr());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + d.filename() + "\"")
                .contentType(MediaType.parseMediaType(d.contentType()))
                .body(d.resource());
    }

    @PostMapping("/assets/{id}/integrity-check")
    @PreAuthorize("hasAnyRole('ADMIN','CURATOR','ARCHIVIST')")
    public Map<String, Object> integrity(@PathVariable Long id, Authentication auth, HttpServletRequest http) {
        IntegrityCheck check = service.integrityCheck(id, auth.getName(), http.getRemoteAddr());
        return Mapper.integrity(check);
    }

    @PostMapping("/assets/{id}/preservation-copy")
    @PreAuthorize("hasAnyRole('ADMIN','CURATOR','ARCHIVIST')")
    public Map<String, Object> preservationCopy(@PathVariable Long id, Authentication auth, HttpServletRequest http) {
        return Mapper.asset(service.createPreservationCopy(id, auth.getName(), http.getRemoteAddr()));
    }
}
