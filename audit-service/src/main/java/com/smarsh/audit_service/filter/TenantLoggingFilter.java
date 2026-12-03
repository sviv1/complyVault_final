package com.smarsh.audit_service.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Filter to extract tenant information from requests and set it in MDC
 * so that all logs for that request get routed to the tenant-specific file.
 */
@Component
@Order(1)
public class TenantLoggingFilter extends OncePerRequestFilter {

    private static final String TENANT_HEADER = "X-Tenant-Id";
    private static final String TENANT_PARAM = "tenantId";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String tenantId = extractTenantId(request);

        if (tenantId != null && !tenantId.isEmpty()) {
            // Set tenant context in MDC for the entire request
            MDC.put("tenantId", tenantId);
        }

        try {
            filterChain.doFilter(request, response);
        } finally {
            // Clean up MDC after request processing
            MDC.clear();
        }
    }

    /**
     * Extract tenant ID from request headers or parameters
     */
    private String extractTenantId(HttpServletRequest request) {
        // First try header
        String tenantId = request.getHeader(TENANT_HEADER);

        // If not found in header, try request parameter
        if (tenantId == null || tenantId.isEmpty()) {
            tenantId = request.getParameter(TENANT_PARAM);
        }

        // If still not found, try to extract from request body or path
        // You can customize this logic based on how your application identifies tenants
        if (tenantId == null || tenantId.isEmpty()) {
            // Example: extract from URL path like /api/v1/tenants/{tenantId}/...
            String path = request.getRequestURI();
            if (path.contains("/tenants/")) {
                String[] pathParts = path.split("/");
                for (int i = 0; i < pathParts.length - 1; i++) {
                    if ("tenants".equals(pathParts[i]) && i + 1 < pathParts.length) {
                        tenantId = pathParts[i + 1];
                        break;
                    }
                }
            }
        }

        return tenantId;
    }
}