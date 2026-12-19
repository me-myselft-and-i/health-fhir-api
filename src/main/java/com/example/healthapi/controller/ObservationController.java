package com.example.healthapi.controller;

import com.example.healthapi.exception.BadRequestException;
import com.example.healthapi.service.FhirService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import org.hl7.fhir.r4.model.Bundle;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;

/**
 * Parameter constraints are enforced by Spring MVC's built-in method validation
 * (HandlerMethodValidationException -> 422 in GlobalExceptionHandler).
 */
@RestController
public class ObservationController {

    private final FhirService fhirService;

    public ObservationController(FhirService fhirService) {
        this.fhirService = fhirService;
    }

    /**
     * Example: GET /observations/glucose?mrn=12345&date=ge2025-08-01&date=le2025-08-11&_count=50
     *
     * Supported date prefixes (FHIR search, day precision, UTC): eq (or none), ge, gt, le, lt.
     */
    @GetMapping(value="/observations/glucose", produces="application/fhir+json")
    public Bundle getGlucose(
            @RequestParam("mrn") @Pattern(regexp="^[A-Za-z0-9-]{1,64}$") String mrn,
            @RequestParam(value="date", required = false) String[] dateFilters,
            @RequestParam(value="_count", defaultValue = "50") @Min(1) @Max(200) int count) {

        OffsetDateTime from = null; // inclusive
        OffsetDateTime to = null;   // exclusive

        if (dateFilters != null) {
            for (String f : dateFilters) {
                String prefix = f.length() > 2 && Character.isLetter(f.charAt(0)) ? f.substring(0, 2) : "eq";
                String value = f.length() > 2 && Character.isLetter(f.charAt(0)) ? f.substring(2) : f;
                OffsetDateTime dayStart = startOfDay(value);
                OffsetDateTime nextDay = dayStart.plusDays(1);

                OffsetDateTime newFrom = null;
                OffsetDateTime newTo = null;
                switch (prefix) {
                    case "eq" -> { newFrom = dayStart; newTo = nextDay; }
                    case "ge" -> newFrom = dayStart;
                    case "gt" -> newFrom = nextDay;
                    case "le" -> newTo = nextDay;   // include the whole day
                    case "lt" -> newTo = dayStart;
                    default -> throw new BadRequestException(
                            "Unsupported date prefix '" + prefix + "'; use eq, ge, gt, le or lt");
                }
                if ((newFrom != null && from != null) || (newTo != null && to != null)) {
                    throw new BadRequestException("Conflicting date filters: each bound may be given only once");
                }
                if (newFrom != null) from = newFrom;
                if (newTo != null) to = newTo;
            }
        }
        if (from != null && to != null && !from.isBefore(to)) {
            throw new BadRequestException("Date range is empty: lower bound is not before upper bound");
        }
        return fhirService.getGlucoseObservations(mrn, from, to, count);
    }

    private OffsetDateTime startOfDay(String d) {
        try {
            return LocalDate.parse(d).atStartOfDay().atOffset(ZoneOffset.UTC);
        } catch (DateTimeParseException e) {
            throw new BadRequestException("Invalid date '" + d + "'; expected YYYY-MM-DD");
        }
    }
}
