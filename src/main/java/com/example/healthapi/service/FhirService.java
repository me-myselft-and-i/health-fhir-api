package com.example.healthapi.service;

import com.example.healthapi.exception.NotFoundException;
import org.hl7.fhir.r4.model.*;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;

@Service
public class FhirService {

    private static final String MRN_SYSTEM = JdbcPatientRepository.MRN_SYSTEM;

    private final JdbcPatientRepository patientRepository;

    public FhirService(JdbcPatientRepository patientRepository) {
        this.patientRepository = patientRepository;
    }

    public Patient findPatientByIdentifier(String system, String value) {
        return patientRepository.findBySystemAndValue(system, value)
                .orElseThrow(() -> new NotFoundException("No Patient matches the given identifier"));
    }

    /**
     * Stub search: returns one demo Observation if it falls inside the date range.
     *
     * @param from inclusive lower bound, or null for no lower bound
     * @param to   exclusive upper bound, or null for no upper bound
     */
    public Bundle getGlucoseObservations(String mrn, OffsetDateTime from, OffsetDateTime to, int count) {
        Bundle b = new Bundle();
        b.setType(Bundle.BundleType.SEARCHSET);

        String effectiveText = "2025-08-11T08:00:00-04:00";
        OffsetDateTime effective = OffsetDateTime.parse(effectiveText);
        boolean inRange = (from == null || !effective.isBefore(from)) && (to == null || effective.isBefore(to));

        if (inRange && count > 0) {
            Observation o = glucoseObservation(mrn, effectiveText);
            o.setId("obs-1");
            b.addEntry().setResource(o);
        }
        b.setTotal(b.getEntry().size());
        return b;
    }

    public DiagnosticReport mapOruToDiagnosticReport() {
        // Minimal DR + contained Observation (skeleton)
        DiagnosticReport dr = new DiagnosticReport();
        dr.setStatus(DiagnosticReport.DiagnosticReportStatus.FINAL);
        dr.getCategoryFirstRep().addCoding().setSystem("http://terminology.hl7.org/CodeSystem/v2-0074").setCode("LAB");
        dr.getCode().addCoding().setSystem("http://loinc.org").setCode("2345-7").setDisplay("Glucose");
        dr.setSubject(new Reference().setIdentifier(new Identifier().setSystem(MRN_SYSTEM).setValue("12345")));
        dr.setEffective(new DateTimeType("2025-08-11T08:00:00-04:00"));

        Observation o = glucoseObservation("12345", "2025-08-11T08:00:00-04:00");
        o.addReferenceRange()
                .setLow(new Quantity().setValue(3.9).setUnit("mmol/L"))
                .setHigh(new Quantity().setValue(7.1).setUnit("mmol/L"));

        // A contained resource must be referenced with a local "#id" reference,
        // otherwise it is not resolvable and HAPI drops it when encoding.
        o.setId("#obs-1");
        dr.addContained(o);
        dr.addResult(new Reference("#obs-1"));

        return dr;
    }

    private Observation glucoseObservation(String mrn, String effective) {
        Observation o = new Observation();
        o.setStatus(Observation.ObservationStatus.FINAL);
        o.getCategoryFirstRep().addCoding()
                .setSystem("http://terminology.hl7.org/CodeSystem/observation-category").setCode("laboratory");
        o.getCode().addCoding().setSystem("http://loinc.org").setCode("2345-7").setDisplay("Glucose");
        o.setSubject(new Reference().setIdentifier(new Identifier().setSystem(MRN_SYSTEM).setValue(mrn)));
        o.setEffective(new DateTimeType(effective));
        o.setValue(new Quantity().setValue(5.6).setUnit("mmol/L").setSystem("http://unitsofmeasure.org").setCode("mmol/L"));
        return o;
    }
}
