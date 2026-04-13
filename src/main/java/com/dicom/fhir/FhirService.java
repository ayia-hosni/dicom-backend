package com.dicom.fhir;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.rest.client.api.IGenericClient;
import ca.uhn.fhir.rest.client.interceptor.LoggingInterceptor;
import com.dicom.dto.StudyDto;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.ImagingStudy;
import org.hl7.fhir.r4.model.Patient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class FhirService {

    @Value("${fhir.server.url}")
    private String fhirServerUrl;

    private final FhirMapper fhirMapper;

    private FhirContext fhirContext;
    private IGenericClient fhirClient;

    @PostConstruct
    public void init() {
        fhirContext = FhirContext.forR4();
        fhirContext.getRestfulClientFactory().setConnectTimeout(30_000);
        fhirContext.getRestfulClientFactory().setSocketTimeout(60_000);
        fhirClient = fhirContext.newRestfulGenericClient(fhirServerUrl);
        fhirClient.registerInterceptor(new LoggingInterceptor(false));
        log.info("FHIR client initialized → {}", fhirServerUrl);
    }

    /**
     * Create or find Patient, then create ImagingStudy.
     * Returns FHIR IDs for both resources.
     */
    public StudyDto.FhirResult pushToFhir(StudyDto.DicomMetadata metadata) {
        try {
            // 1. Check if patient already exists by identifier
            String existingPatientId = findPatientByIdentifier(metadata.getPatientId());

            String fhirPatientId;
            Object patientResult;

            if (existingPatientId != null) {
                log.info("Patient already in FHIR: {}", existingPatientId);
                fhirPatientId = existingPatientId;
                patientResult = java.util.Map.of("id", existingPatientId, "status", "existing");
            } else {
                Patient patient = fhirMapper.toFhirPatient(metadata);
                Patient created = fhirClient.create().resource(patient).execute().getResource();
                fhirPatientId = created.getIdElement().getIdPart();
                log.info("Created FHIR Patient: {}", fhirPatientId);
                patientResult = java.util.Map.of("id", fhirPatientId, "status", "created",
                        "resourceType", "Patient");
            }

            // 2. Create ImagingStudy
            ImagingStudy imagingStudy = fhirMapper.toFhirImagingStudy(metadata, fhirPatientId);
            ImagingStudy createdStudy = fhirClient.create()
                    .resource(imagingStudy)
                    .execute()
                    .getResource();
            String imagingStudyId = createdStudy.getIdElement().getIdPart();
            log.info("Created FHIR ImagingStudy: {}", imagingStudyId);

            Object imagingResult = java.util.Map.of(
                    "id", imagingStudyId,
                    "status", "created",
                    "resourceType", "ImagingStudy",
                    "patientRef", "Patient/" + fhirPatientId
            );

            return StudyDto.FhirResult.builder()
                    .patient(patientResult)
                    .imagingStudy(imagingResult)
                    .build();

        } catch (Exception e) {
            log.error("FHIR push failed: {}", e.getMessage());
            return StudyDto.FhirResult.builder()
                    .patient(java.util.Map.of("error", e.getMessage()))
                    .imagingStudy(java.util.Map.of("error", "Skipped due to patient failure"))
                    .build();
        }
    }

    /**
     * Search FHIR server for a Patient by DICOM patient ID identifier.
     * Returns FHIR id if found, null otherwise.
     */
    private String findPatientByIdentifier(String patientId) {
        try {
            Bundle bundle = fhirClient.search()
                    .forResource(Patient.class)
                    .where(Patient.IDENTIFIER.exactly()
                            .systemAndIdentifier("urn:dicom:patient-id", patientId))
                    .returnBundle(Bundle.class)
                    .execute();

            List<Bundle.BundleEntryComponent> entries = bundle.getEntry();
            if (!entries.isEmpty()) {
                Patient found = (Patient) entries.get(0).getResource();
                return found.getIdElement().getIdPart();
            }
        } catch (Exception e) {
            log.warn("Patient search failed: {}", e.getMessage());
        }
        return null;
    }

    /**
     * Fetch a FHIR Patient resource as JSON string (for the GET /fhir endpoint)
     */
    public String getPatientJson(String fhirPatientId) {
        Patient patient = fhirClient.read()
                .resource(Patient.class)
                .withId(fhirPatientId)
                .execute();
        return fhirContext.newJsonParser().setPrettyPrint(true).encodeResourceToString(patient);
    }

    /**
     * Fetch a FHIR ImagingStudy resource as JSON string
     */
    public String getImagingStudyJson(String fhirImagingStudyId) {
        ImagingStudy study = fhirClient.read()
                .resource(ImagingStudy.class)
                .withId(fhirImagingStudyId)
                .execute();
        return fhirContext.newJsonParser().setPrettyPrint(true).encodeResourceToString(study);
    }
}
