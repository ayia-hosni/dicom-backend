package com.dicom.config;

import com.dicom.dto.StudyDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<StudyDto.ErrorResponse> handleRuntimeException(RuntimeException ex) {
        log.error("Runtime error: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(StudyDto.ErrorResponse.builder()
                        .error("NOT_FOUND")
                        .message(ex.getMessage())
                        .status(404)
                        .build());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<StudyDto.ErrorResponse> handleFileSizeException(MaxUploadSizeExceededException ex) {
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(StudyDto.ErrorResponse.builder()
                        .error("FILE_TOO_LARGE")
                        .message("File size exceeds the maximum allowed limit (100MB)")
                        .status(413)
                        .build());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<StudyDto.ErrorResponse> handleGenericException(Exception ex) {
        log.error("Unexpected error: {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(StudyDto.ErrorResponse.builder()
                        .error("INTERNAL_ERROR")
                        .message("An unexpected error occurred")
                        .status(500)
                        .build());
    }
}
