package com.dicom.service;

import com.dicom.dto.StudyDto;
import com.dicom.fhir.FhirService;
import com.dicom.model.Study;
import com.dicom.repository.StudyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class StudyService {

    private final DicomService dicomService;
    private final StudyRepository studyRepository;
    private final FhirService fhirService;

    /**
     * Full pipeline: parse → store → push to FHIR
     */
    @Transactional
    public StudyDto.UploadResponse uploadDicom(MultipartFile file) throws IOException {

        // 1. Extract metadata + upload to Orthanc
        StudyDto.DicomMetadata metadata = dicomService.processAndUpload(file);

        // 2. Check for duplicate study UID
        if (studyRepository.existsByStudyUid(metadata.getStudyUid())) {
            Study existing = studyRepository.findByStudyUid(metadata.getStudyUid()).orElseThrow();
            log.info("Duplicate study UID — returning existing record: {}", existing.getId());
            return StudyDto.UploadResponse.builder()
                    .study(toResponse(existing))
                    .message("Study already exists")
                    .build();
        }

        // 3. Save to DB (preliminary — before FHIR)
        Study study = Study.builder()
                .patientName(metadata.getPatientName())
                .patientId(metadata.getPatientId())
                .modality(metadata.getModality())
                .studyUid(metadata.getStudyUid())
                .orthancId(metadata.getOrthancId())
                .studyDate(metadata.getStudyDate())
                .institutionName(metadata.getInstitutionName())
                .seriesCount(metadata.getSeriesCount())
                .build();
        study = studyRepository.save(study);

        // 4. Push to FHIR server
        StudyDto.FhirResult fhirResult = fhirService.pushToFhir(metadata);

        // 5. Update DB with FHIR IDs
        if (fhirResult.getPatient() instanceof Map<?, ?> p && p.containsKey("id")) {
            study.setFhirPatientId((String) p.get("id"));
        }
        if (fhirResult.getImagingStudy() instanceof Map<?, ?> is && is.containsKey("id")) {
            study.setFhirImagingStudyId((String) is.get("id"));
        }
        study = studyRepository.save(study);

        log.info("Upload complete for study ID: {}", study.getId());

        return StudyDto.UploadResponse.builder()
                .study(toResponse(study))
                .fhir(fhirResult)
                .message("Upload successful")
                .build();
    }

    public List<StudyDto.StudyResponse> getAllStudies() {
        return studyRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public StudyDto.StudyResponse getStudyById(Long id) {
        Study study = studyRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Study not found: " + id));
        return toResponse(study);
    }

    public List<StudyDto.StudyResponse> searchByPatient(String query) {
        return studyRepository.findByPatientNameContainingIgnoreCase(query).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public List<StudyDto.StudyResponse> getByModality(String modality) {
        return studyRepository.findByModality(modality.toUpperCase()).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public String getFhirPatientJson(Long studyId) {
        Study study = studyRepository.findById(studyId)
                .orElseThrow(() -> new RuntimeException("Study not found: " + studyId));
        if (study.getFhirPatientId() == null) {
            throw new RuntimeException("No FHIR Patient ID for study: " + studyId);
        }
        return fhirService.getPatientJson(study.getFhirPatientId());
    }

    public String getFhirImagingStudyJson(Long studyId) {
        Study study = studyRepository.findById(studyId)
                .orElseThrow(() -> new RuntimeException("Study not found: " + studyId));
        if (study.getFhirImagingStudyId() == null) {
            throw new RuntimeException("No FHIR ImagingStudy ID for study: " + studyId);
        }
        return fhirService.getImagingStudyJson(study.getFhirImagingStudyId());
    }

    // ─────────────────────────────────────────────────────────────────────────

    private StudyDto.StudyResponse toResponse(Study study) {
        return StudyDto.StudyResponse.builder()
                .id(study.getId())
                .patientName(study.getPatientName())
                .patientId(study.getPatientId())
                .modality(study.getModality())
                .studyUid(study.getStudyUid())
                .orthancId(study.getOrthancId())
                .fhirPatientId(study.getFhirPatientId())
                .fhirImagingStudyId(study.getFhirImagingStudyId())
                .studyDate(study.getStudyDate())
                .institutionName(study.getInstitutionName())
                .createdAt(study.getCreatedAt())
                .build();
    }
}
