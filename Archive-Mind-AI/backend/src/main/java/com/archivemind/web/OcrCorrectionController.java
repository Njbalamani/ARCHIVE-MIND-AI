package com.archivemind.web;

import com.archivemind.service.DocumentService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/ocr")
public class OcrCorrectionController {

    private final DocumentService service;

    public OcrCorrectionController(DocumentService service) {
        this.service = service;
    }

    @PostMapping("/{ocrId}/correct")
    @PreAuthorize("hasAnyRole('ADMIN','CURATOR','ARCHIVIST','RESEARCHER')")
    public Map<String, Object> correct(@PathVariable Long ocrId,
                                       @RequestBody DocumentController.Correction body,
                                       Authentication auth, HttpServletRequest http) {
        return service.correct(ocrId, body.text(), auth.getName(), http.getRemoteAddr());
    }
}
