package com.example.healthapi.config;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.parser.DataFormatException;
import org.hl7.fhir.instance.model.api.IBaseResource;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.HttpOutputMessage;
import org.springframework.http.MediaType;
import org.springframework.http.converter.AbstractHttpMessageConverter;
import org.springframework.http.converter.HttpMessageNotReadableException;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;

/**
 * Serializes HAPI FHIR resources with the FHIR JSON parser instead of Jackson,
 * so responses are valid FHIR (resourceType, primitive extensions, contained resources).
 */
public class FhirHttpMessageConverter extends AbstractHttpMessageConverter<IBaseResource> {

    public static final MediaType FHIR_JSON = MediaType.valueOf("application/fhir+json");

    private final FhirContext fhirContext;

    public FhirHttpMessageConverter(FhirContext fhirContext) {
        super(StandardCharsets.UTF_8, FHIR_JSON, MediaType.APPLICATION_JSON);
        this.fhirContext = fhirContext;
    }

    @Override
    protected boolean supports(Class<?> clazz) {
        return IBaseResource.class.isAssignableFrom(clazz);
    }

    @Override
    protected IBaseResource readInternal(Class<? extends IBaseResource> clazz, HttpInputMessage inputMessage)
            throws IOException {
        try (InputStreamReader reader = new InputStreamReader(inputMessage.getBody(), StandardCharsets.UTF_8)) {
            return fhirContext.newJsonParser().parseResource(clazz, reader);
        } catch (DataFormatException e) {
            throw new HttpMessageNotReadableException("Invalid FHIR JSON: " + e.getMessage(), e, inputMessage);
        }
    }

    @Override
    protected void writeInternal(IBaseResource resource, HttpOutputMessage outputMessage) throws IOException {
        Writer writer = new OutputStreamWriter(outputMessage.getBody(), StandardCharsets.UTF_8);
        fhirContext.newJsonParser().setPrettyPrint(true).encodeResourceToWriter(resource, writer);
        writer.flush();
    }
}
