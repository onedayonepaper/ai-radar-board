package com.radarboard.domain.outbox;

import com.radarboard.domain.outbox.AuditLog.AuditAction;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(AuditAction action, Long userId, String entityType, String entityId,
                    String ipAddress, String userAgent, Map<String, Object> details) {
        try {
            AuditLog auditLog = AuditLog.builder()
                    .action(action)
                    .userId(userId)
                    .entityType(entityType)
                    .entityId(entityId)
                    .ipAddress(ipAddress)
                    .userAgent(userAgent)
                    .details(details)
                    .build();

            auditLogRepository.save(auditLog);
            log.debug("Audit log: action={}, userId={}, entity={}:{}", action, userId, entityType, entityId);
        } catch (Exception e) {
            log.error("Failed to write audit log", e);
        }
    }

    public void logLoginSuccess(Long userId, String ipAddress, String userAgent) {
        log(AuditAction.LOGIN_SUCCESS, userId, "User", userId.toString(), ipAddress, userAgent, null);
    }

    public void logLoginFail(String email, String ipAddress, String userAgent) {
        log(AuditAction.LOGIN_FAIL, null, "User", email, ipAddress, userAgent, Map.of("email", email));
    }

    public void logLogout(Long userId, String ipAddress) {
        log(AuditAction.LOGOUT, userId, "User", userId.toString(), ipAddress, null, null);
    }

    public void logRegister(Long userId, String email, String ipAddress) {
        log(AuditAction.REGISTER, userId, "User", userId.toString(), ipAddress, null, Map.of("email", email));
    }

    public void logBookmarkAdd(Long userId, Long hnId, String ipAddress) {
        log(AuditAction.BOOKMARK_ADD, userId, "Bookmark", hnId.toString(), ipAddress, null, null);
    }

    public void logBookmarkDelete(Long userId, Long hnId, String ipAddress) {
        log(AuditAction.BOOKMARK_DELETE, userId, "Bookmark", hnId.toString(), ipAddress, null, null);
    }

    public void logCollectionCreate(Long userId, Long collectionId, String name, String ipAddress) {
        log(AuditAction.COLLECTION_CREATE, userId, "Collection", collectionId.toString(), ipAddress, null, Map.of("name", name));
    }

    public void logKeywordUpdate(Long userId, String keyword, String action, String ipAddress) {
        log(AuditAction.KEYWORD_UPDATE, userId, "AiKeyword", keyword, ipAddress, null, Map.of("action", action));
    }
}
