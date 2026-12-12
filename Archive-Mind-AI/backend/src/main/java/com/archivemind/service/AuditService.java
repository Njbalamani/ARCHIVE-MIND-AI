package com.archivemind.service;

import com.archivemind.domain.AuditLog;
import com.archivemind.repo.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    private final AuditLogRepository repo;

    public AuditService(AuditLogRepository repo) {
        this.repo = repo;
    }

    @Transactional
    public void log(String actor, String action, String entityType, Long entityId, String detail, String ip) {
        AuditLog log = new AuditLog();
        log.setActor(actor == null ? "anonymous" : actor);
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setDetail(detail);
        log.setIpAddress(ip);
        repo.save(log);
    }
}
