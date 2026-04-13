package com.dicom.controller;

import com.dicom.dto.StudyDto;
import com.dicom.service.StudyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "DICOM API", description = "Upload and query DICOM studies with FHIR integration")
public class DicomController {

    private final StudyService studyService;

    // ─────────────────────────────────────────────────────────────────────────
    // Upload
    // ─────────────────────────────────────────────────────────────────────────

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
        summary = "Upload a DICOM file",
        description = "Parses metadata, stores in DB, uploads to Orthanc, creates FHIR Patient + ImagingStudy"
    )
    public ResponseEntity<StudyDto.UploadResponse> uploadDicom(
            @RequestPart("file") MultipartFile file) {

        if (file.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }

        String filename = file.getOriginalFilename();
        if (filename == null || (!filename.endsWith(".dcm") && !filename.endsWith(".DCM"))) {
            log.warn("Non-.dcm file uploaded: {}", filename);
        }

        try {
            StudyDto.UploadResponse response = studyService.uploadDicom(file);
            return ResponseEntity.ok(response);
        } catch (IOException e) {
            log.error("Upload failed: {}", e.getMessage());
            return ResponseEntity.internalServerError().build();
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Studies CRUD
    // ─────────────────────────────────────────────────────────────────────────

    @GetMapping("/studies")
    @Operation(summary = "List all studies")
    public ResponseEntity<List<StudyDto.StudyResponse>> getAllStudies() {
        return ResponseEntity.ok(studyService.getAllStudies());
    }

    @GetMapping("/studies/{id}")
    @Operation(summary = "Get a study by ID")
    public ResponseEntity<StudyDto.StudyResponse> getStudy(@PathVariable Long id) {
        return ResponseEntity.ok(studyService.getStudyById(id));
    }

    @GetMapping("/studies/search")
    @Operation(summary = "Search studies by patient name")
    public ResponseEntity<List<StudyDto.StudyResponse>> searchStudies(
            @RequestParam String q) {
        return ResponseEntity.ok(studyService.searchByPatient(q));
    }

    @GetMapping("/studies/modality/{modality}")
    @Operation(summary = "Filter studies by modality (e.g. CT, MR, XA)")
    public ResponseEntity<List<StudyDto.StudyResponse>> getByModality(
            @PathVariable String modality) {
        return ResponseEntity.ok(studyService.getByModality(modality));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // FHIR Endpoints
    // ─────────────────────────────────────────────────────────────────────────

    @GetMapping(value = "/studies/{id}/fhir/patient", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Get FHIR Patient resource for a study")
    public ResponseEntity<String> getFhirPatient(@PathVariable Long id) {
        String json = studyService.getFhirPatientJson(id);
        return ResponseEntity.ok()
                .contentType(MediaType.valueOf("application/fhir+json"))
                .body(json);
    }

    @GetMapping(value = "/studies/{id}/fhir/imaging-study", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Get FHIR ImagingStudy resource for a study")
    public ResponseEntity<String> getFhirImagingStudy(@PathVariable Long id) {
        String json = studyService.getFhirImagingStudyJson(id);
        return ResponseEntity.ok()
                .contentType(MediaType.valueOf("application/fhir+json"))
                .body(json);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Health Check
    // ─────────────────────────────────────────────────────────────────────────

    @GetMapping("/health")
    @Operation(summary = "Health check")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("DICOM Backend is running");
    }
}
