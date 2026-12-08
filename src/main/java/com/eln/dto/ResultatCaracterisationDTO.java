package com.eln.dto;

import com.eln.model.Enums.TypeMesure;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDateTime;

public class ResultatCaracterisationDTO {
    @Getter
    @Setter
    @Schema(name = "ResultatCaracterisationRequest")
    public static class Request {
        @NotNull
        private TypeMesure type;

        @NotNull
        private LocalDateTime dateMesure;

        private Double valeur;
        @Size(max = 255)
        private String unite;
        @Size(max = 255)
        private String cheminFichierBrut;
        private String notes;
    }

    @Getter
    @Setter
    @Schema(name = "ResultatCaracterisationResponse")
    public static class Response {
        private Long id;
        private TypeMesure type;
        private LocalDateTime dateMesure;
        private Double valeur;
        private String unite;
        private String cheminFichierBrut;
        private String notes;
    }
}
