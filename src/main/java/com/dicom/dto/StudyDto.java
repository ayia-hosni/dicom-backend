package com.dicom.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

public class StudyDto {

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DicomMetadata {
        private String patientName;
        private String patientId;
        private String modality;
        private String studyUid;
        private String orthancId;
        private String studyDate;
        private String institutionName;
        private Integer seriesCount;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StudyResponse {
        private Long id;
        private String patientName;
        private String patientId;
        private String modality;
        private String studyUid;
        private String orthancId;
        private String fhirPatientId;
        private String fhirImagingStudyId;
        private String studyDate;
        private String institutionName;
        private LocalDateTime createdAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UploadResponse {
        private StudyResponse study;
        private FhirResult fhir;
        private String message;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FhirResult {
        private Object patient;
        private Object imagingStudy;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ErrorResponse {
        private String error;
        private String message;
        private int status;
    }
}
