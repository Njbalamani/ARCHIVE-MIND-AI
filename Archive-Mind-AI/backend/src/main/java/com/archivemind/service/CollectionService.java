package com.archivemind.service;

import com.archivemind.domain.Collection;
import com.archivemind.domain.Enums;
import com.archivemind.repo.CollectionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class CollectionService {

    private final CollectionRepository repo;
    private final AccessService access;

    public CollectionService(CollectionRepository repo, AccessService access) {
        this.repo = repo;
        this.access = access;
    }

    @Transactional(readOnly = true)
    public List<Collection> list(Authentication auth) {
        return repo.findAllByOrderByNameAsc().stream()
                .filter(c -> access.canViewCollection(c, auth))
                .toList();
    }

    @Transactional(readOnly = true)
    public Collection get(Long id, Authentication auth) {
        Collection c = repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Collection not found"));
        if (!access.canViewCollection(c, auth)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Collection is not accessible");
        }
        return c;
    }

    @Transactional
    public Collection create(Collection c) {
        if (repo.existsByCode(c.getCode())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Collection code already exists");
        }
        c.setId(null);
        if (c.getSensitivity() == null) c.setSensitivity(Enums.SensitivityLevel.PUBLIC);
        return repo.save(c);
    }

    @Transactional
    public Collection update(Long id, Collection patch) {
        Collection c = repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Collection not found"));
        c.setName(patch.getName());
        c.setDescription(patch.getDescription());
        c.setCategory(patch.getCategory());
        if (patch.getSensitivity() != null) c.setSensitivity(patch.getSensitivity());
        c.setRegion(patch.getRegion());
        c.setNotes(patch.getNotes());
        return repo.save(c);
    }

    @Transactional
    public void delete(Long id) {
        if (!repo.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Collection not found");
        }
        repo.deleteById(id);
    }
}
