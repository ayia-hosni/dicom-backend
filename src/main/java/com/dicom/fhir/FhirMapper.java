package com.dicom.fhir;

import com.dicom.dto.StudyDto;
import org.hl7.fhir.r4.model.*;
import org.springframework.stereotype.Component;

import java.util.Collections;

@Component
public class FhirMapper {

    /**
     * Map DICOM metadata → FHIR Patient resource
     */
    public Patient toFhirPatient(StudyDto.DicomMetadata metadata) {
        Patient patient = new Patient();

        // Identifier
        patient.addIdentifier()
                .setSystem("urn:dicom:patient-id")
                .setValue(metadata.getPatientId());

        // Name — split "LastName^FirstName" DICOM format
        HumanName name = new HumanName();
        String raw = metadata.getPatientName();
        if (raw != null && raw.contains("^")) {
            String[] parts = raw.split("\\^");
            name.setFamily(parts[0]);
            if (parts.length > 1) name.addGiven(parts[1]);
        } else {
            name.setText(raw);
        }
        patient.setName(Collections.singletonList(name));

        patient.setActive(true);

        return patient;
    }

    /**
     * Map DICOM metadata → FHIR ImagingStudy resource
     */
    public ImagingStudy toFhirImagingStudy(StudyDto.DicomMetadata metadata, String fhirPatientId) {
        ImagingStudy imagingStudy = new ImagingStudy();

        // Status
        imagingStudy.setStatus(ImagingStudy.ImagingStudyStatus.AVAILABLE);

        // Identifier (Study Instance UID)
        imagingStudy.addIdentifier()
                .setSystem("urn:dicom:uid")
                .setValue("urn:oid:" + metadata.getStudyUid());

        // Subject (Patient reference)
        String ref = (fhirPatientId != null)
                ? "Patient/" + fhirPatientId
                : "Patient/" + metadata.getPatientId();
        imagingStudy.setSubject(new Reference(ref));

        // Modality
        Coding modality = new Coding()
                .setSystem("http://dicom.nema.org/resources/ontology/DCM")
                .setCode(metadata.getModality());
        imagingStudy.addModality(modality);

        // Number of series
        if (metadata.getSeriesCount() != null) {
            imagingStudy.setNumberOfSeries(metadata.getSeriesCount());
        }

        // Description (institution)
        if (metadata.getInstitutionName() != null && !metadata.getInstitutionName().isEmpty()) {
            imagingStudy.setDescription(metadata.getInstitutionName());
        }

        return imagingStudy;
    }
}
