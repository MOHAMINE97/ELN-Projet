package com.eln.dto;

import com.eln.model.Enums.TypeEtape;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.*;

import java.time.LocalDateTime;

public class EtapeProcedeDTO {

    @Getter
    @Setter
    @Schema(name = "EtapeProcedeRequest")
    public static class Request {
        @NotNull
        private TypeEtape type;

        @NotNull
        private LocalDateTime dateExecution;

        private Double temperatureCelsius;
        @Positive
        private Double dureeMinutes;
        @Positive
        private Double pressionMbar;
        private Double puissancePlasmaWatts;
        private String parametresComplementairesJson;
        private String notes;
    }

    @Getter
    @Setter
    @Schema(name = "EtapeProcedeResponse")
    public static class Response {
        private Long id;
        private TypeEtape type;
        private LocalDateTime dateExecution;
        private Double temperatureCelsius;
        private Double dureeMinutes;
        private Double pressionMbar;
        private Double puissancePlasmaWatts;
        private String parametresComplementairesJson;
        private String notes;
    }
}
