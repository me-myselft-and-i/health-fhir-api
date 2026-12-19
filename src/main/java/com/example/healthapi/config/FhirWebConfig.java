package com.example.healthapi.config;

import ca.uhn.fhir.context.FhirContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

@Configuration
public class FhirWebConfig implements WebMvcConfigurer {

    /** FhirContext is expensive to create; share one instance. */
    @Bean
    public FhirContext fhirContext() {
        return FhirContext.forR4();
    }

    @Override
    public void extendMessageConverters(List<HttpMessageConverter<?>> converters) {
        // Must come before Jackson, which would otherwise serialize HAPI's bean getters.
        converters.add(0, new FhirHttpMessageConverter(fhirContext()));
    }
}
