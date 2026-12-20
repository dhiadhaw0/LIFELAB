package com.lifelab.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@TestConfiguration(proxyBeanMethods = false)
public class TestEmailConfig {

    /** Primary over SmtpEmailService, so no mail ever leaves the test JVM. */
    @Bean
    @Primary
    CapturingEmailService capturingEmailService() {
        return new CapturingEmailService();
    }
}
