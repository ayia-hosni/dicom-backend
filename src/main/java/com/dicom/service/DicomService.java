package com.dicom.service;

import com.dicom.dto.StudyDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dcm4che3.data.Attributes;
import org.dcm4che3.data.Tag;
import org.dcm4che3.io.DicomInputStream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.reactive.function.client.WebClient;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class DicomService {

    @Value("${orthanc.url}")
    private String orthancUrl;

    private final WebClient.Builder webClientBuilder;

    /**
     * Parse DICOM file and extract metadata
     */
    public StudyDto.DicomMetadata extractMetadata(MultipartFile file) throws IOException {
        File tempFile = saveTempFile(file);
        try {
            return parseDicom(tempFile);
        } finally {
            Files.deleteIfExists(tempFile.toPath());
        }
    }

    /**
     * Parse DICOM file, extract metadata, and upload to Orthanc
     */
    public StudyDto.DicomMetadata processAndUpload(MultipartFile file) throws IOException {
        File tempFile = saveTempFile(file);
        try {
            StudyDto.DicomMetadata metadata = parseDicom(tempFile);
            String orthancId = uploadToOrthanc(tempFile);
            metadata.setOrthancId(orthancId);
            return metadata;
        } finally {
            Files.deleteIfExists(tempFile.toPath());
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Private helpers
    // ─────────────────────────────────────────────────────────────────────────

    private StudyDto.DicomMetadata parseDicom(File file) throws IOException {
        try (DicomInputStream dis = new DicomInputStream(file)) {
            Attributes attrs = dis.readDataset();

            String patientName = attrs.getString(Tag.PatientName, "Unknown");
            String patientId   = attrs.getString(Tag.PatientID, "Unknown");
            String modality    = attrs.getString(Tag.Modality, "Unknown");
            String studyUid    = attrs.getString(Tag.StudyInstanceUID, "Unknown");
            String studyDate   = attrs.getString(Tag.StudyDate, "");
            String institution = attrs.getString(Tag.InstitutionName, "");
            int seriesCount    = attrs.getInt(Tag.NumberOfStudyRelatedSeries, 0);

            log.info("Parsed DICOM: patient={}, modality={}", patientName, modality);

            return StudyDto.DicomMetadata.builder()
                    .patientName(patientName)
                    .patientId(patientId)
                    .modality(modality)
                    .studyUid(studyUid)
                    .studyDate(studyDate)
                    .institutionName(institution)
                    .seriesCount(seriesCount)
                    .build();
        }
    }

    private String uploadToOrthanc(File file) throws IOException {
        byte[] dicomBytes = Files.readAllBytes(file.toPath());

        try {
            Map<?, ?> response = webClientBuilder.build()
                    .post()
                    .uri(orthancUrl + "/instances")
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .bodyValue(dicomBytes)
                    .retrieve()
                    .bodyToMono(Map.class)
                    .block();

            if (response != null && response.containsKey("ID")) {
                String orthancId = (String) response.get("ID");
                log.info("Uploaded to Orthanc, ID: {}", orthancId);
                return orthancId;
            }
        } catch (Exception e) {
            log.warn("Could not upload to Orthanc: {}", e.getMessage());
        }

        return null;
    }

    private File saveTempFile(MultipartFile file) throws IOException {
        String originalFilename = file.getOriginalFilename();
        String suffix = (originalFilename != null && originalFilename.contains("."))
                ? originalFilename.substring(originalFilename.lastIndexOf('.'))
                : ".dcm";

        File tempFile = File.createTempFile("dicom_", suffix);
        try (FileOutputStream fos = new FileOutputStream(tempFile)) {
            fos.write(file.getBytes());
        }
        return tempFile;
    }
}
