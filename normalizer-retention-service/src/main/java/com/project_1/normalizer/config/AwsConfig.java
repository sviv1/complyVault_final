package com.project_1.normalizer.config;

import com.project_1.normalizer.normaliser_exceptions.NotYetImplementedException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import software.amazon.awssdk.services.s3.S3Client;

/**
 * Dummy AWS config for now.
 * Later we will provide a real S3Client bean.
 */

@Profile("s3")
@Configuration
public class AwsConfig {
    @Bean
    public S3Client s3Client() {
        throw new NotYetImplementedException("S3Client is not yet implemented. Ask AWS team for details.");
    }
}
