package com.example.healthapi;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Own in-memory DB per test context, so schema.sql does not run twice against a shared one
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:${random.uuid};MODE=Oracle;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class ApiIntegrationTests {

    private static final String MRN_SYSTEM = "https://hosp.example.org/mrn";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    private String bearer;

    @BeforeEach
    void obtainToken() throws Exception {
        String body = mvc.perform(post("/oauth/token")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("grant_type", "client_credentials")
                        .param("client_id", "demo-client")
                        .param("client_secret", "demo-secret"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode json = mapper.readTree(body);
        bearer = "Bearer " + json.get("access_token").asText();
    }

    @Test
    void patientFoundReturnsFhirJsonFromDatabase() throws Exception {
        mvc.perform(get("/Patient").param("identifier", MRN_SYSTEM + "|12345").header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceType").value("Patient"))
                .andExpect(jsonPath("$.identifier[0].value").value("12345"))
                .andExpect(jsonPath("$.birthDate").value("1980-01-01"));
    }

    @Test
    void unknownPatientIs404OperationOutcome() throws Exception {
        mvc.perform(get("/Patient").param("identifier", MRN_SYSTEM + "|NOPE").header("Authorization", bearer))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.resourceType").value("OperationOutcome"))
                .andExpect(jsonPath("$.issue[0].code").value("not-found"));
    }

    @Test
    void malformedIdentifierIs422() throws Exception {
        mvc.perform(get("/Patient").param("identifier", "12345").header("Authorization", bearer))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(get("/Patient").param("identifier", " ").header("Authorization", bearer))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void missingParameterIs400NotServerError() throws Exception {
        mvc.perform(get("/Patient").header("Authorization", bearer))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.resourceType").value("OperationOutcome"));
    }

    @Test
    void invalidTokenIs401() throws Exception {
        mvc.perform(get("/Patient").param("identifier", MRN_SYSTEM + "|12345").header("Authorization", "Bearer demo-token-123"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void wrongClientSecretIsRejected() throws Exception {
        mvc.perform(post("/oauth/token")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("grant_type", "client_credentials")
                        .param("client_id", "demo-client")
                        .param("client_secret", "wrong"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void observationParametersAreValidated() throws Exception {
        mvc.perform(get("/observations/glucose").param("mrn", "';DROP--").header("Authorization", bearer))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(get("/observations/glucose").param("mrn", "12345").param("_count", "100000").header("Authorization", bearer))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void leDateIncludesTheWholeDay() throws Exception {
        // Demo observation is at 2025-08-11T08:00-04:00
        mvc.perform(get("/observations/glucose").param("mrn", "12345")
                        .param("date", "ge2025-08-01", "le2025-08-11").header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceType").value("Bundle"))
                .andExpect(jsonPath("$.total").value(1));
        mvc.perform(get("/observations/glucose").param("mrn", "12345")
                        .param("date", "lt2025-08-11").header("Authorization", bearer))
                .andExpect(jsonPath("$.total").value(0));
        mvc.perform(get("/observations/glucose").param("mrn", "12345")
                        .param("date", "le2025-08-01", "le2025-08-11").header("Authorization", bearer))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void demoReportKeepsContainedObservation() throws Exception {
        mvc.perform(get("/demo/oru-to-dr"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceType").value("DiagnosticReport"))
                .andExpect(jsonPath("$.contained[0].id").value("obs-1"))
                .andExpect(jsonPath("$.result[0].reference").value("#obs-1"));
    }
}
