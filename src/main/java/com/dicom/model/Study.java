package com.dicom.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "studies")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Study {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "patient_name")
    private String patientName;

    @Column(name = "patient_id")
    private String patientId;

    @Column(name = "modality")
    private String modality;

    @Column(name = "study_uid", unique = true)
    private String studyUid;

    @Column(name = "orthanc_id")
    private String orthancId;

    @Column(name = "fhir_patient_id")
    private String fhirPatientId;

    @Column(name = "fhir_imaging_study_id")
    private String fhirImagingStudyId;

    @Column(name = "study_date")
    private String studyDate;

    @Column(name = "series_count")
    private Integer seriesCount;

    @Column(name = "institution_name")
    private String institutionName;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
