package com.example.healthapi.controller;

import com.example.healthapi.service.FhirService;
import org.hl7.fhir.r4.model.DiagnosticReport;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MappingDemoController {

    private final FhirService fhirService;

    public MappingDemoController(FhirService fhirService) {
        this.fhirService = fhirService;
    }

    @GetMapping(value="/demo/oru-to-dr", produces="application/fhir+json")
    public DiagnosticReport demoMapping() {
        return fhirService.mapOruToDiagnosticReport();
    }
}
