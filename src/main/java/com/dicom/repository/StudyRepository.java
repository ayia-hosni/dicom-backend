package com.dicom.repository;

import com.dicom.model.Study;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StudyRepository extends JpaRepository<Study, Long> {

    Optional<Study> findByStudyUid(String studyUid);

    List<Study> findByPatientId(String patientId);

    List<Study> findByPatientNameContainingIgnoreCase(String patientName);

    List<Study> findByModality(String modality);

    boolean existsByStudyUid(String studyUid);
}
