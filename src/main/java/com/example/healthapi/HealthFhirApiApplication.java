package com.example.healthapi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

// No username/password users: auth is bearer-token only (see security.TokenService).
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class HealthFhirApiApplication {
    public static void main(String[] args) {
        SpringApplication.run(HealthFhirApiApplication.class, args);
    }
}
