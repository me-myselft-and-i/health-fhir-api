# Health FHIR API — Spring Boot sample

This project scaffolds endpoints and artifacts from your 3rd‑round interview prep:

- `GET /Patient?identifier=system|value` — Patient lookup (404 if no match)
- `GET /observations/glucose?mrn=...&date=geYYYY-MM-DD&date=leYYYY-MM-DD&_count=50` — glucose Observations (date prefixes `eq`/none, `ge`, `gt`, `le`, `lt`; day precision, UTC; `le` includes the whole day)
- `GET /demo/oru-to-dr` — sample HL7v2 ORU→FHIR DiagnosticReport mapping (skeleton)
- OperationOutcome-based error responses (401, 404, 405, 422, 500; 500s are logged with a correlation ID)
- OpenAPI spec in `src/main/resources/openapi.yaml`
- Jenkinsfile pipeline (build/test/contract/security stubs)
- `scripts/cleanse.sh` — Bash script to de-identify a CSV (drop PHI columns)

## Build & Run
```bash
mvn spring-boot:run
# Swagger UI (if enabled): http://localhost:8080/swagger-ui/index.html
```

## Notes
- Uses HAPI FHIR R4 models, serialized with the HAPI JSON parser (`FhirHttpMessageConverter`), to produce proper FHIR JSON.
- Request logging excludes query strings, headers and payloads, since they carry PHI (MRNs, identifiers).


## Security (Mock OAuth2)
This sample includes a minimal **client-credentials** mock:

- `POST /oauth/token` with form fields `grant_type=client_credentials`, `client_id`, `client_secret` (defaults in `application.properties`).
- Receive a random `access_token` that expires after `demo.oauth.tokenTtl` (default 1 hour). Use it as `Authorization: Bearer <token>` for protected endpoints. Tokens are held in memory, so they are lost on restart.
- Client id/secret and TTL are normal Spring properties: set them in `application.properties`, as env vars (`DEMO_OAUTH_CLIENTSECRET=...`) or as `-Ddemo.oauth.clientSecret=...`. Change the default secret for any shared environment.

**Protected endpoints:** `/Patient`, `/observations/**`  
**Open:** `/oauth/token`, `/demo/**`, `/swagger-ui/**`, `/v3/api-docs/**`

## Postman
Import:
- `docs/Health-FHIR-API.postman_collection.json`
- `docs/Local-Dev.postman_environment.json`

Run in order:
1. **Get Token (client_credentials)** → sets `access_token`
2. **GET Patient by identifier**
3. **GET Glucose Observations**

You can run via Newman in CI as a next step.


## JDBC-backed Patient repo
Patients are read through `JdbcPatientRepository` from an **H2 (Oracle mode)** database. See `schema.sql` and `data.sql`. Override to use Oracle/PostgreSQL by changing `spring.datasource.*` in `application.properties`.

## Newman CI
Run Postman tests in CI or locally:
```bash
bash scripts/newman-run.sh
```

## MuleSoft samples
See `mule-samples/hl7v2-to-fhir` for a **DataWeave** transform and an **MUnit** test validating HL7v2 → FHIR mapping.
