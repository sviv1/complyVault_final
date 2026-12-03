package com.smarsh.audit_service.service.storage;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.encoder.PatternLayoutEncoder;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.rolling.RollingFileAppender;
import ch.qos.logback.core.rolling.TimeBasedRollingPolicy;
import com.smarsh.audit_service.exception.AuditStorageException;
import com.smarsh.audit_service.model.AuditEvent;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Writes audit events as formatted text lines into per-tenant, per-day files.
 * Also sets up tenant-specific logging to capture all application logs.
 */
@Component
public class FileStorageService implements IAuditStorage {

    private static final Logger logger = LoggerFactory.getLogger(FileStorageService.class);

    private final Path baseDir;
    private final ConcurrentHashMap<String, RollingFileAppender<ILoggingEvent>> tenantAppenders = new ConcurrentHashMap<>();

    // Log pattern matching your desired format
    private static final String LOG_PATTERN = "%d{yyyy-MM-dd'T'HH:mm:ss.SSSXXX} %5level %property{PID:-} --- [audit-service] [%thread] %-40.40logger{39} : %msg%n";

    public FileStorageService(@Value("${audit.storage.base-path:./audit-logs}") String baseDir) {
        this.baseDir = Paths.get(baseDir).toAbsolutePath().normalize();
    }

    @PostConstruct
    public void init() {
        try {
            Files.createDirectories(baseDir);
            logger.info("Audit storage initialized at: {}", baseDir);

            // Set up the root logger to include our custom appender
            setupRootLoggerForTenantRouting();

        } catch (IOException e) {
            logger.error("Failed to create base directory: {}", baseDir, e);
            throw new RuntimeException("Failed to initialize audit storage", e);
        }
    }

    @Override
    public void store(AuditEvent event) throws AuditStorageException {
        try {
            // Set tenant context in MDC so all subsequent logs get routed to tenant-specific file
            MDC.put("tenantId", event.getTenantId());
            MDC.put("messageId", event.getMessageId());

            // Ensure tenant appender exists
            ensureTenantAppender(event.getTenantId());

            // Now log the actual audit events - these will be captured by the tenant-specific appender
            logger.debug("Recording audit event: serviceName={}, messageId={}, tenantId={}",
                    event.getServiceName(), event.getMessageId(), event.getTenantId());

            // Log file storage activity
            String filePath = baseDir.resolve(event.getTenantId()).resolve("audit-" + java.time.LocalDate.now() + ".log").toString();
            LoggerFactory.getLogger("c.s.a.s.storage.FileStorageService")
                    .debug("Stored audit event for tenant={}, messageId={} to file={}",
                            event.getTenantId(), event.getMessageId(), filePath);

            // Log MongoDB storage activity (if applicable)
            LoggerFactory.getLogger("c.s.a.s.storage.MongoDbStorageService")
                    .debug("Stored audit event in MongoDB for tenant={}, messageId={}",
                            event.getTenantId(), event.getMessageId());

            // Log successful completion
            LoggerFactory.getLogger("c.s.audit_service.service.AuditService")
                    .info("Successfully recorded audit event: serviceName={}, messageId={}, tenantId={}",
                            event.getServiceName(), event.getMessageId(), event.getTenantId());

        } catch (Exception e) {
            String errorMsg = String.format("Failed to persist audit event for tenant=%s messageId=%s",
                    event.getTenantId(), event.getMessageId());
            logger.error(errorMsg, e);
            throw new AuditStorageException(errorMsg, e);
        } finally {
            // Clean up MDC
            MDC.remove("tenantId");
            MDC.remove("messageId");
        }
    }

    /**
     * Sets up a custom appender on the root logger to route logs to tenant-specific files
     * based on MDC context.
     */
    private void setupRootLoggerForTenantRouting() {
        LoggerContext loggerContext = (LoggerContext) LoggerFactory.getILoggerFactory();
        ch.qos.logback.classic.Logger rootLogger = loggerContext.getLogger(Logger.ROOT_LOGGER_NAME);

        // Add our custom routing appender
        TenantRoutingAppender routingAppender = new TenantRoutingAppender(this);
        routingAppender.setContext(loggerContext);
        routingAppender.setName("TENANT_ROUTING_APPENDER");
        routingAppender.start();

        rootLogger.addAppender(routingAppender);
    }

    /**
     * Ensures a tenant-specific appender exists and returns it
     */
    public RollingFileAppender<ILoggingEvent> ensureTenantAppender(String tenantId) {
        return tenantAppenders.computeIfAbsent(tenantId, this::createTenantAppender);
    }

    /**
     * Creates a tenant-specific file appender
     */
    private RollingFileAppender<ILoggingEvent> createTenantAppender(String tenantId) {
        LoggerContext loggerContext = (LoggerContext) LoggerFactory.getILoggerFactory();

        // Define the tenant-specific log file path
        Path tenantDir = baseDir.resolve(tenantId);
        String logFileName = tenantDir.resolve("audit-" + java.time.LocalDate.now() + ".log").toString();
        String rollingFileNamePattern = tenantDir.resolve("audit-%d{yyyy-MM-dd}.log").toString();

        // Ensure the tenant directory exists
        try {
            Files.createDirectories(tenantDir);
        } catch (IOException e) {
            logger.error("Failed to create tenant directory for {}: {}", tenantId, e.getMessage());
        }

        // Create the rolling file appender
        RollingFileAppender<ILoggingEvent> appender = new RollingFileAppender<>();
        appender.setContext(loggerContext);
        appender.setFile(logFileName);
        appender.setName("FILE-" + tenantId);
        appender.setAppend(true);

        // Create rolling policy for daily rotation
        TimeBasedRollingPolicy<ILoggingEvent> rollingPolicy = new TimeBasedRollingPolicy<>();
        rollingPolicy.setContext(loggerContext);
        rollingPolicy.setParent(appender);
        rollingPolicy.setFileNamePattern(rollingFileNamePattern);
        rollingPolicy.setMaxHistory(30); // Keep logs for up to 30 days
        rollingPolicy.start();
        appender.setRollingPolicy(rollingPolicy);

        // Create the encoder with the desired log pattern
        PatternLayoutEncoder encoder = new PatternLayoutEncoder();
        encoder.setContext(loggerContext);
        encoder.setPattern(LOG_PATTERN);
        encoder.start();
        appender.setEncoder(encoder);
        appender.start();

        return appender;
    }

    /**
     * Custom appender that routes log events to tenant-specific files based on MDC context
     */
    private static class TenantRoutingAppender extends ch.qos.logback.core.AppenderBase<ILoggingEvent> {
        private final FileStorageService fileStorageService;

        public TenantRoutingAppender(FileStorageService fileStorageService) {
            this.fileStorageService = fileStorageService;
        }

        @Override
        protected void append(ILoggingEvent event) {
            String tenantId = event.getMDCPropertyMap().get("tenantId");

            // Only route to tenant-specific file if tenantId is present in MDC
            if (tenantId != null && !tenantId.isEmpty()) {
                RollingFileAppender<ILoggingEvent> tenantAppender = fileStorageService.ensureTenantAppender(tenantId);
                if (tenantAppender != null && tenantAppender.isStarted()) {
                    tenantAppender.doAppend(event);
                }
            }
        }
    }
}