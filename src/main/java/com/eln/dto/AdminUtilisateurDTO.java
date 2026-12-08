package com.eln.dto;

import com.eln.model.Enums.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

public class AdminUtilisateurDTO {

    @Getter
    @AllArgsConstructor
    @Schema(name = "AdminUtilisateurResponse")
    public static class Response {
        private Long id;
        private String email;
        private String nom;
        private Role role;
    }
}
