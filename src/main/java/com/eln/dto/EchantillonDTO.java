package com.eln.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

public class EchantillonDTO {
    // Ce que le client envoie pour créer un échantillon
    @Getter
    @Setter
    @Schema(name = "EchantillonCreateRequest")
    public static class CreateRequest {
        @NotBlank
        @Size(max = 255)
        private String reference;

        @NotBlank
        @Size(max = 255)
        private String materiau;

        @Size(max = 255)
        private String description;
    }

    // Ce que l'API renvoie : résumé (liste)
    @Getter
    @Setter
    @Schema(name = "EchantillonSummaryResponse")
    public static class SummaryResponse {
        private Long id;
        private String reference;
        private String materiau;
        private LocalDateTime dateCreation;
        private String proprietaireNom;
    }

    // Ce que l'API renvoie : détail complet avec historique
    @Getter
    @Setter
    @Schema(name = "EchantillonDetailResponse")
    public static class DetailResponse {
        private Long id;
        private String reference;
        private String materiau;
        private String description;
        private LocalDateTime dateCreation;
        private String proprietaireNom;
        private List<EtapeProcedeDTO.Response> etapes;
        private List<ResultatCaracterisationDTO.Response> resultats;
    }
}
