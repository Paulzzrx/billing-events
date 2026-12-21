package com.paulzzrx.notifications.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Values from the "app.aws" section of application.yml. */
@ConfigurationProperties(prefix = "app.aws")
public record AwsProperties(
        String region,
        String endpoint,
        String accessKey,
        String secretKey,
        String chargePaidQueue
) {
}
