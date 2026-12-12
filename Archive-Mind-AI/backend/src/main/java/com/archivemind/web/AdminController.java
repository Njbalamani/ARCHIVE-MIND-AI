package com.archivemind.web;

import com.archivemind.domain.AccessPolicy;
import com.archivemind.domain.AppUser;
import com.archivemind.domain.Collection;
import com.archivemind.domain.Enums;
import com.archivemind.domain.Artifact;
import com.archivemind.repo.*;
import com.archivemind.service.AuditService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    public record CreateUserRequest(String username, String password, String displayName, String email, String role) {}
    public record AccessPolicyRequest(Long artifactId, Long collectionId, String principalType,
                                      String principalName, String permission, String notes) {}

    private final AppUserRepository userRepo;
    private final AuditLogRepository auditRepo;
    private final AccessPolicyRepository policyRepo;
    private final ArtifactRepository artifactRepo;
    private final CollectionRepository collectionRepo;
    private final PasswordEncoder encoder;
    private final AuditService audit;

    public AdminController(AppUserRepository userRepo, AuditLogRepository auditRepo,
                           AccessPolicyRepository policyRepo, ArtifactRepository artifactRepo,
                           CollectionRepository collectionRepo, PasswordEncoder encoder, AuditService audit) {
        this.userRepo = userRepo;
        this.auditRepo = auditRepo;
        this.policyRepo = policyRepo;
        this.artifactRepo = artifactRepo;
        this.collectionRepo = collectionRepo;
        this.encoder = encoder;
        this.audit = audit;
    }

    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public List<Map<String, Object>> users() {
        return userRepo.findAllByOrderByUsernameAsc().stream().map(Mapper::user).toList();
    }

    @PostMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> createUser(@RequestBody CreateUserRequest body,
                                          Authentication auth, HttpServletRequest http) {
        if (userRepo.existsByUsername(body.username())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already exists");
        }
        if (body.password() == null || body.password().length() < 8) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be at least 8 characters");
        }
        AppUser user = new AppUser();
        user.setUsername(body.username());
        user.setPasswordHash(encoder.encode(body.password()));
        user.setDisplayName(body.displayName() == null ? body.username() : body.displayName());
        user.setEmail(body.email());
        try {
            user.setRole(body.role() == null ? Enums.Role.PUBLIC_VISITOR : Enums.Role.valueOf(body.role().toUpperCase()));
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown role: " + body.role());
        }
        user.setEnabled(true);
        AppUser saved = userRepo.save(user);
        audit.log(auth.getName(), "USER_CREATE", "AppUser", saved.getId(), saved.getUsername(), http.getRemoteAddr());
        return Mapper.user(saved);
    }

    @GetMapping("/audit")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> auditLogs(@RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "50") int size) {
        Page<com.archivemind.domain.AuditLog> result = auditRepo.findAllByOrderByCreatedAtDesc(
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 200)));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("content", result.getContent().stream().map(Mapper::audit).toList());
        out.put("totalElements", result.getTotalElements());
        out.put("totalPages", result.getTotalPages());
        out.put("page", result.getNumber());
        out.put("size", result.getSize());
        return out;
    }

    @GetMapping("/access-policies")
    @PreAuthorize("hasAnyRole('ADMIN','CURATOR','ARCHIVIST')")
    public List<Map<String, Object>> policies() {
        return policyRepo.findAllByOrderByCreatedAtDesc().stream().map(Mapper::accessPolicy).toList();
    }

    @PostMapping("/access-policies")
    @PreAuthorize("hasAnyRole('ADMIN','CURATOR','ARCHIVIST')")
    public Map<String, Object> createPolicy(@RequestBody AccessPolicyRequest body,
                                            Authentication auth, HttpServletRequest http) {
        AccessPolicy policy = new AccessPolicy();
        if (body.artifactId() != null) {
            Artifact artifact = artifactRepo.findById(body.artifactId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Artifact not found"));
            policy.setArtifact(artifact);
        }
        if (body.collectionId() != null) {
            Collection collection = collectionRepo.findById(body.collectionId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Collection not found"));
            policy.setCollection(collection);
        }
        try {
            policy.setPrincipalType(body.principalType() == null ? Enums.AccessPrincipalType.ROLE
                    : Enums.AccessPrincipalType.valueOf(body.principalType().toUpperCase()));
            policy.setPermission(body.permission() == null ? Enums.PermissionType.READ
                    : Enums.PermissionType.valueOf(body.permission().toUpperCase()));
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid principal type or permission");
        }
        policy.setPrincipalName(body.principalName());
        policy.setNotes(body.notes());
        AccessPolicy saved = policyRepo.save(policy);
        audit.log(auth.getName(), "ACCESS_POLICY_CREATE", "AccessPolicy", saved.getId(),
                body.principalType() + ":" + body.principalName(), http.getRemoteAddr());
        return Mapper.accessPolicy(saved);
    }
}
