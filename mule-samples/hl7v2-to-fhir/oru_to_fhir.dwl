%dw 2.0
output application/json skipNullOn="everywhere"

var hl7 = read(payload, "application/hl7-v2")

// Offset applied to HL7 timestamps that carry a time but no offset.
// FHIR requires an offset on any dateTime with a time part. Set to the sending site's zone.
var defaultOffset = "-04:00"

// HL7 v2 TS/DTM (YYYYMMDD[HHMM[SS[.S+]]][+/-ZZZZ]) -> FHIR dateTime; null if absent/unparseable.
fun hl7ToFhirDateTime(ts) = do {
  var s = trim((ts default "") as String)
  var m = s match /^(\d{4})(\d{2})(\d{2})(?:(\d{2})(\d{2})(\d{2})?(?:\.\d+)?)?([+-]\d{4})?$/
  ---
  if (isEmpty(m)) null
  else if (isEmpty(m[4])) "$(m[1])-$(m[2])-$(m[3])"
  else do {
    var offset = if (isEmpty(m[7])) defaultOffset else m[7][0 to 2] ++ ":" ++ m[7][3 to 4]
    var secs = if (isEmpty(m[6])) "00" else m[6]
    ---
    "$(m[1])-$(m[2])-$(m[3])T$(m[4]):$(m[5]):$(secs)$(offset)"
  }
}

// Numeric string -> Number; null if absent or not a number.
fun toNumber(v) = do {
  var s = trim((v default "") as String)
  ---
  if (s matches /^-?\d+(\.\d+)?$/) s as Number else null
}

var mrn = hl7.PID[0].PID_3[0].cx_1
var effective = hl7ToFhirDateTime(hl7.OBR[0].OBR_7.lts_1)
var unit = hl7.OBX[0].OBX_6[0].ce_1 default "mmol/L"
var range = ((hl7.OBX[0].OBX_7[0].tx_1 default "") as String) splitBy "-"

var subject = if (isEmpty(mrn)) null else {
  identifier: {
    system: "https://hosp.example.org/mrn",
    value: mrn
  }
}
---
{
  resourceType: "DiagnosticReport",
  contained: [
    {
      resourceType: "Observation",
      id: "obs-1",
      status: "final",
      category: [{
        coding: [{
          system: "http://terminology.hl7.org/CodeSystem/observation-category",
          code: "laboratory"
        }]
      }],
      code: {
        coding: [{
          system: "http://loinc.org",
          code: "2345-7",
          display: "Glucose"
        }]
      },
      subject: subject,
      effectiveDateTime: effective,
      valueQuantity: if (toNumber(hl7.OBX[0].OBX_5[0].value) == null) null else {
        value: toNumber(hl7.OBX[0].OBX_5[0].value),
        unit: unit,
        system: "http://unitsofmeasure.org",
        code: unit
      },
      referenceRange: if (sizeOf(range) != 2) null else [
        {
          low: { value: toNumber(range[0]), unit: unit },
          high: { value: toNumber(range[1]), unit: unit }
        }
      ]
    }
  ],
  status: "final",
  category: [{
    coding: [{
      system: "http://terminology.hl7.org/CodeSystem/v2-0074",
      code: "LAB"
    }]
  }],
  code: {
    coding: [{
      system: "http://loinc.org",
      code: "2345-7",
      display: "Glucose"
    }]
  },
  subject: subject,
  effectiveDateTime: effective,
  // Contained resources are referenced locally with "#id"
  result: [ { reference: "#obs-1" } ]
}
