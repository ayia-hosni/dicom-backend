# 🏥 DICOM Backend — Spring Boot + FHIR

A production-style DICOM ingestion backend built with **Spring Boot 3**, **PostgreSQL**, **Orthanc**, and **HAPI FHIR R4**.

---

## 📦 Tech Stack

| Layer | Technology |
|---|---|
| Backend | Spring Boot 3.2 (Java 17) |
| DICOM Parsing | dcm4che 5.x |
| DICOM Storage | Orthanc |
| FHIR Integration | HAPI FHIR R4 |
| Database | PostgreSQL 16 |
| API Docs | Springdoc OpenAPI (Swagger UI) |
| Containerization | Docker + Docker Compose |

---

## 📁 Project Structure

```
dicom-backend/
├── src/main/java/com/dicom/
│   ├── DicomApplication.java          # Entry point
│   ├── controller/
│   │   └── DicomController.java       # REST endpoints
│   ├── service/
│   │   ├── StudyService.java          # Orchestration logic
│   │   └── DicomService.java          # DICOM parsing + Orthanc upload
│   ├── fhir/
│   │   ├── FhirMapper.java            # DICOM → FHIR resource mapping
│   │   └── FhirService.java           # HAPI FHIR client
│   ├── model/
│   │   └── Study.java                 # JPA entity
│   ├── repository/
│   │   └── StudyRepository.java       # Spring Data JPA
│   ├── dto/
│   │   └── StudyDto.java              # Request / Response DTOs
│   └── config/
│       ├── AppConfig.java             # Beans (WebClient, OpenAPI)
│       └── GlobalExceptionHandler.java
├── src/main/resources/
│   └── application.properties
├── Dockerfile
├── docker-compose.yml
└── pom.xml
```

---

## 🚀 Quick Start

### Prerequisites
- Docker Desktop installed and running

### Run

```bash
docker-compose up --build
```

First run downloads images and builds the JAR (~3–5 minutes).

---

## 🌍 Access URLs

| Service | URL |
|---|---|
| **Swagger UI** | http://localhost:8000/docs |
| **API Docs JSON** | http://localhost:8000/api-docs |
| **Orthanc Web UI** | http://localhost:8042 |
| **HAPI FHIR** | http://localhost:8080/fhir |

---

## 📡 API Endpoints

### Upload
```http
POST /api/upload
Content-Type: multipart/form-data
Body: file=<your.dcm>
```

### List All Studies
```http
GET /api/studies
```

### Get Study by ID
```http
GET /api/studies/{id}
```

### Search by Patient Name
```http
GET /api/studies/search?q=John
```

### Filter by Modality
```http
GET /api/studies/modality/CT
```

### Get FHIR Patient
```http
GET /api/studies/{id}/fhir/patient
```

### Get FHIR ImagingStudy
```http
GET /api/studies/{id}/fhir/imaging-study
```

---

## 🔄 Processing Pipeline

```
Upload .dcm file
      │
      ▼
Parse DICOM (dcm4che)
  • PatientName, PatientID
  • Modality, StudyInstanceUID
  • StudyDate, InstitutionName
      │
      ▼
Upload to Orthanc → get orthancId
      │
      ▼
Save to PostgreSQL
      │
      ▼
Push to HAPI FHIR
  • Create Patient (or reuse existing)
  • Create ImagingStudy
      │
      ▼
Return full response (metadata + FHIR IDs)
```

---

## 🧪 Test with Sample DICOM

Download a free test DICOM file:
https://www.dicomlibrary.com

Then:
1. Open http://localhost:8000/docs
2. Use `POST /api/upload` to upload the `.dcm` file
3. Call `GET /api/studies` to see the result
4. Visit http://localhost:8080/fhir/Patient to see FHIR resources

---

## ⚙️ Configuration (application.properties)

```properties
orthanc.url=http://orthanc:8042
fhir.server.url=http://hapi-fhir:8080/fhir
spring.datasource.url=jdbc:postgresql://db:5432/dicom_db
```

Override via environment variables in docker-compose.yml.

---

## 🔥 Next Steps

- [ ] JWT Authentication (Spring Security)
- [ ] Role-based access (Doctor / Admin / Viewer)
- [ ] Async processing (Spring @Async or Kafka)
- [ ] Insurance layer (CPT codes + ICD-10)
- [ ] DICOMweb (WADO-RS / STOW-RS / QIDO-RS)
- [ ] Cloud storage (S3 for DICOM files)
