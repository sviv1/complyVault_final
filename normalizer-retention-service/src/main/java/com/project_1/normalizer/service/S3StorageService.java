package com.project_1.normalizer.service;

import com.project_1.normalizer.model.CanonicalMessage;
import com.project_1.normalizer.normaliser_exceptions.NotYetImplementedException;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Profile("s3")
@Service
public class S3StorageService implements StorageService {

    @Override
    public void store(CanonicalMessage message, String raw) {
        // TODO: implement S3 logic here (using S3Client)
        throw new NotYetImplementedException("S3 Storage is not implemented yet!");
    }
}



