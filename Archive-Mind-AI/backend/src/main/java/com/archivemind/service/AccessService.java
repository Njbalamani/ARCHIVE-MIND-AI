package com.archivemind.service;

import com.archivemind.domain.Artifact;
import com.archivemind.domain.Collection;
import com.archivemind.domain.Enums;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AccessService {

    public String roleOf(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) return null;
        return auth.getAuthorities().stream()
                .map(a -> a.getAuthority())
                .filter(a -> a.startsWith("ROLE_"))
                .map(a -> a.substring(5))
                .findFirst().orElse(null);
    }

    public boolean canManage(Authentication auth) {
        String role = roleOf(auth);
        return role != null && List.of("ADMIN", "CURATOR", "ARCHIVIST").contains(role);
    }

    public boolean isAdmin(Authentication auth) {
        return "ADMIN".equals(roleOf(auth));
    }

    public boolean canView(Artifact artifact, Authentication auth) {
        if (artifact == null) return false;
        String role = roleOf(auth);
        if (artifact.isPublicVisible() && artifact.getSensitivity() == Enums.SensitivityLevel.PUBLIC) {
            return true;
        }
        if (role == null) return false;
        return switch (role) {
            case "ADMIN", "CURATOR", "ARCHIVIST" -> true;
            case "RESEARCHER" -> artifact.getSensitivity() != Enums.SensitivityLevel.CONFIDENTIAL;
            default -> false;
        };
    }

    public boolean canViewCollection(Collection collection, Authentication auth) {
        if (collection == null) return false;
        if (collection.getSensitivity() == Enums.SensitivityLevel.PUBLIC) return true;
        String role = roleOf(auth);
        if (role == null) return false;
        return switch (role) {
            case "ADMIN", "CURATOR", "ARCHIVIST" -> true;
            case "RESEARCHER" -> collection.getSensitivity() != Enums.SensitivityLevel.CONFIDENTIAL;
            default -> false;
        };
    }

    public List<Artifact> filter(List<Artifact> artifacts, Authentication auth) {
        return artifacts.stream().filter(a -> canView(a, auth)).toList();
    }
}
