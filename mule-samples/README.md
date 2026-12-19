# MuleSoft DataWeave + MUnit Sample

This folder demonstrates a minimal **HL7 v2 ORU_R01 → FHIR (R4)** mapping using **DataWeave 2.0** and a corresponding **MUnit** test.

- `oru_to_fhir.dwl` — DataWeave transform that reads HL7 v2 and emits a FHIR DiagnosticReport with a contained Observation.
- `hl7v2_to_fhir_test.munit` — MUnit test validating key fields (MRN, valueQuantity, resource types).

Use with Anypoint Studio / Mule runtime (this is a snippet, not a full Mule app). Add these into a project and wire an HTTP listener + Transform Message component for a quick PoC.
