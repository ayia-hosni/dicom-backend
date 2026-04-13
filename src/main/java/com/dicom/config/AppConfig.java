package com.dicom.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;

@Configuration
public class AppConfig {

    @Bean
    public WebClient.Builder webClientBuilder() {
        return WebClient.builder();
    }

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("DICOM Backend API")
                        .description("DICOM ingestion with Orthanc storage and HAPI FHIR integration")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("DICOM Team")
                                .email("admin@dicom-backend.com")))
                .servers(List.of(
                        new Server().url("http://localhost:8000").description("Local")
                ));
    }
}
