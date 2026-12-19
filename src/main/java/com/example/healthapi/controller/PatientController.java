package com.example.healthapi.controller;

import com.example.healthapi.exception.BadRequestException;
import com.example.healthapi.service.FhirService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.hl7.fhir.r4.model.Patient;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PatientController {

    private final FhirService fhirService;

    public PatientController(FhirService fhirService) {
        this.fhirService = fhirService;
    }

    /**
     * Example: GET /Patient?identifier=system|value
     */
    @GetMapping(value = "/Patient", produces = "application/fhir+json")
    public Patient getPatientByIdentifier(
            @RequestParam("identifier") @NotBlank String identifier) {

        String[] parts = identifier.split("\\|", 2);
        if (parts.length != 2 || parts[0].isBlank() || parts[1].isBlank()) {
            throw new BadRequestException("identifier must be in the form system|value");
        }
        String system = parts[0];
        String value = parts[1];
        return fhirService.findPatientByIdentifier(system, value);
    }
}
