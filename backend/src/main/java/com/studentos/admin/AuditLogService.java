package com.studentos.admin;

import com.studentos.security.UserPrincipal;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;

@Service
public class AuditLogService {
    private final AuditLogRepository repository;

    public AuditLogService(AuditLogRepository repository) { this.repository = repository; }

    public AuditLog record(UserPrincipal actor, String action, String targetType, Long targetId, String description) {
        AuditLog log = new AuditLog();
        log.setActorId(actor.id());
        log.setActorRole(actor.role());
        log.setAction(action);
        log.setTargetType(targetType);
        log.setTargetId(targetId);
        log.setDescription(description);
        return repository.save(log);
    }

    public Page<AdminDtos.AuditView> list(String search, String action, Long actorId, String targetType,
                                          java.time.LocalDateTime from, java.time.LocalDateTime to,
                                          int page, int size, String sortDirection) {
        Sort sort = Sort.by("createdAt");
        sort = "asc".equalsIgnoreCase(sortDirection) ? sort.ascending() : sort.descending();
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), sort);
        Page<AuditLog> result = repository.findAll((root, query, cb) -> {
            java.util.List<jakarta.persistence.criteria.Predicate> predicates = new java.util.ArrayList<>();
            if (search != null && !search.isBlank()) {
                String term = "%" + search.trim().toLowerCase(java.util.Locale.ROOT) + "%";
                predicates.add(cb.or(cb.like(cb.lower(root.get("action")), term), cb.like(cb.lower(root.get("description")), term)));
            }
            if (action != null && !action.isBlank()) predicates.add(cb.equal(root.get("action"), action.trim().toUpperCase(java.util.Locale.ROOT)));
            if (actorId != null) predicates.add(cb.equal(root.get("actorId"), actorId));
            if (targetType != null && !targetType.isBlank()) predicates.add(cb.equal(root.get("targetType"), targetType.trim().toUpperCase(java.util.Locale.ROOT)));
            if (from != null) predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from));
            if (to != null) predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), to));
            return cb.and(predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
        }, pageable);
        return result.map(AuditLogService::view);
    }

    static AdminDtos.AuditView view(AuditLog log) {
        return new AdminDtos.AuditView(log.getId(), log.getActorId(), log.getActorRole(), log.getAction(),
                log.getTargetType(), log.getTargetId(), log.getDescription(), log.getIpAddress(), log.getCreatedAt());
    }
}
