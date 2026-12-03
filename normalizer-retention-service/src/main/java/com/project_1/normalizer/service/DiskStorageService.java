package com.project_1.normalizer.service;

import com.project_1.normalizer.model.CanonicalMessage;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Profile("disk")
@Service
public class DiskStorageService implements StorageService {
    // constructor injection, AuditClient etc.
    @Override
    public void store(CanonicalMessage message, String raw) {
        // existing disk logic (write file, audit, handle exceptions),
        // but throw ProcessingException on fatal failures (don't swallow).
    }
}
