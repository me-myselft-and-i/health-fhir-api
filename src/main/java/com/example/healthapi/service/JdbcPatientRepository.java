package com.example.healthapi.service;

import org.hl7.fhir.r4.model.DateType;
import org.hl7.fhir.r4.model.Enumerations;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Patient;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

@Repository
public class JdbcPatientRepository {

    public static final String MRN_SYSTEM = "https://hosp.example.org/mrn";

    private final JdbcTemplate jdbcTemplate;

    public JdbcPatientRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /** Looks up a patient by FHIR identifier; only the hospital MRN system is supported. */
    public Optional<Patient> findBySystemAndValue(String system, String value) {
        if (!MRN_SYSTEM.equals(system)) {
            return Optional.empty();
        }
        return findByMrn(value);
    }

    public Optional<Patient> findByMrn(String mrn) {
        String sql = "SELECT mrn, family, given, birth, gender FROM patients WHERE mrn = ?";
        return jdbcTemplate.query(sql, (rs, rowNum) -> map(rs), mrn).stream().findFirst();
    }

    private Patient map(ResultSet rs) throws SQLException {
        Patient p = new Patient();
        p.addIdentifier(new Identifier().setSystem(MRN_SYSTEM).setValue(rs.getString("mrn")));
        p.addName().setFamily(rs.getString("family")).addGiven(rs.getString("given"));

        String g = rs.getString("gender");
        Enumerations.AdministrativeGender gender = Enumerations.AdministrativeGender.UNKNOWN;
        if ("male".equalsIgnoreCase(g)) gender = Enumerations.AdministrativeGender.MALE;
        else if ("female".equalsIgnoreCase(g)) gender = Enumerations.AdministrativeGender.FEMALE;
        else if ("other".equalsIgnoreCase(g)) gender = Enumerations.AdministrativeGender.OTHER;
        p.setGender(gender);

        Date birth = rs.getDate("birth");
        if (birth != null) {
            p.setBirthDateElement(new DateType(birth.toLocalDate().toString()));
        }
        return p;
    }
}
