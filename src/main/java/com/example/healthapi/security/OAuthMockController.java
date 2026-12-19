package com.example.healthapi.security;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class OAuthMockController {

    private final TokenService tokenService;

    public OAuthMockController(TokenService tokenService) {
        this.tokenService = tokenService;
    }

    @PostMapping(value="/oauth/token", consumes=MediaType.APPLICATION_FORM_URLENCODED_VALUE, produces=MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> token(@RequestBody MultiValueMap<String, String> form) {
        if (!"client_credentials".equals(form.getFirst("grant_type"))) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "unsupported_grant_type",
                    "error_description", "Only client_credentials is supported"));
        }
        if (!tokenService.clientMatches(form.getFirst("client_id"), form.getFirst("client_secret"))) {
            return ResponseEntity.status(401).body(Map.of(
                    "error", "invalid_client",
                    "error_description", "Invalid client credentials"));
        }
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(Map.of(
                        "access_token", tokenService.issue(),
                        "token_type", "Bearer",
                        "expires_in", tokenService.ttlSeconds(),
                        "scope", "patient.read observation.read"));
    }
}
