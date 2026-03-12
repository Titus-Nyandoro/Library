package com.library.audit;

import com.library.model.entity.AuditLog;
import com.library.repository.AuditLogRepository;
import com.library.security.service.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;

/**
 * Cross-cutting concern: every controller method is logged automatically.
 * No controller or service needs to call a logging method manually.
 *
 * Logs: who, what endpoint, from where, how long, success or failure.
 * Structured log format is parseable by ELK, Datadog, or Grafana Loki.
 */
@Aspect
@Component
@RequiredArgsConstructor
@Slf4j
public class ApiAuditAspect {

    private final AuditLogRepository auditLogRepository;

    private static final long SLOW_REQUEST_THRESHOLD_MS = 2000;

    @Around("execution(* com.library.controller..*(..))")
    public Object auditApiCall(ProceedingJoinPoint joinPoint) throws Throwable {
        long start = System.currentTimeMillis();
        HttpServletRequest request = getCurrentRequest();

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String userEmail = resolveUserEmail(auth);
        Long userId = resolveUserId(auth);

        String method    = request != null ? request.getMethod() : "UNKNOWN";
        String uri       = request != null ? request.getRequestURI() : "UNKNOWN";
        String ip        = request != null ? resolveClientIp(request) : "UNKNOWN";
        String userAgent = request != null ? request.getHeader("User-Agent") : "UNKNOWN";

        Throwable caughtException = null;
        try {
            return joinPoint.proceed();
        } catch (Throwable ex) {
            caughtException = ex;
            throw ex;
        } finally {
            long durationMs = System.currentTimeMillis() - start;
            String result = caughtException == null ? "SUCCESS" : "FAILURE";

            // Structured log — every field on one line for log aggregators
            log.info("API_AUDIT user={} method={} uri={} ip={} result={} duration={}ms",
                userEmail, method, uri, ip, result, durationMs);

            // Alert on slow requests
            if (durationMs > SLOW_REQUEST_THRESHOLD_MS) {
                log.warn("SLOW_REQUEST uri={} duration={}ms user={} — investigate N+1 or missing indexes",
                    uri, durationMs, userEmail);
            }

            // Persist destructive operations to audit_log table
            if (isDestructiveOperation(method, uri)) {
                persistAuditLog(userId, userEmail, method, uri, ip, userAgent, result, durationMs);
            }
        }
    }

    @Async
    protected void persistAuditLog(Long userId, String userEmail, String method,
                                    String uri, String ip, String userAgent,
                                    String result, long durationMs) {
        try {
            auditLogRepository.save(AuditLog.builder()
                .userId(userId)
                .userEmail(userEmail)
                .action(deriveAction(method, uri))
                .resourceType(deriveResourceType(uri))
                .httpMethod(method)
                .requestUri(uri)
                .ipAddress(ip)
                .userAgent(userAgent)
                .result(result)
                .durationMs(durationMs)
                .timestamp(LocalDateTime.now())
                .build());
        } catch (Exception e) {
            // Audit log failure must NEVER affect the actual request
            log.error("Failed to persist audit log: {}", e.getMessage());
        }
    }

    private boolean isDestructiveOperation(String method, String uri) {
        return "DELETE".equals(method)
            || "POST".equals(method)
            || ("PUT".equals(method) && !uri.contains("/return"));
    }

    private String deriveAction(String method, String uri) {
        String resource = deriveResourceType(uri);
        return switch (method) {
            case "POST"   -> resource + "_CREATED";
            case "PUT"    -> resource + "_UPDATED";
            case "PATCH"  -> resource + "_PATCHED";
            case "DELETE" -> resource + "_DELETED";
            default       -> resource + "_ACCESSED";
        };
    }

    private String deriveResourceType(String uri) {
        if (uri.contains("/books"))  return "BOOK";
        if (uri.contains("/users"))  return "USER";
        if (uri.contains("/loans"))  return "LOAN";
        if (uri.contains("/auth"))   return "AUTH";
        return "UNKNOWN";
    }

    private String resolveUserEmail(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) return "anonymous";
        return auth.getName();
    }

    private Long resolveUserId(Authentication auth) {
        if (auth == null || !(auth.getPrincipal() instanceof UserPrincipal principal)) return null;
        return principal.getId();
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private HttpServletRequest getCurrentRequest() {
        try {
            ServletRequestAttributes attrs =
                (ServletRequestAttributes) RequestContextHolder.currentRequestAttributes();
            return attrs.getRequest();
        } catch (Exception e) {
            return null;
        }
    }
}
