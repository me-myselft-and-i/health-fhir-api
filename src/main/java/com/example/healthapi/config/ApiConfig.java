package com.example.healthapi.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.filter.CommonsRequestLoggingFilter;

@Configuration
public class ApiConfig {

    @Bean
    public CommonsRequestLoggingFilter requestLoggingFilter() {
        CommonsRequestLoggingFilter loggingFilter = new CommonsRequestLoggingFilter();
        loggingFilter.setIncludeClientInfo(true);
        loggingFilter.setIncludeHeaders(false); // Avoid logging PHI
        loggingFilter.setIncludeQueryString(false); // Query strings carry MRNs and identifiers (PHI)
        loggingFilter.setIncludePayload(false); // Avoid payload logging to protect PHI
        return loggingFilter;
    }
}
