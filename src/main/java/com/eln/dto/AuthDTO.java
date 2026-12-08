package com.eln.dto;

import com.eln.model.Enums.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.*;

import java.time.Instant;

public class AuthDTO {

    @Getter
    @Setter
    @Schema(name = "AuthRegisterRequest")
    public static class RegisterRequest {
        @NotBlank
        @Email
        @Size(max = 255)
        private String email;

        @NotBlank
        @Size(min = 8, message = "Le mot de passe doit contenir au moins 8 caractères")
        private String motDePasse;

        @NotBlank
        @Size(max = 255)
        private String nom;
    }

    @Getter
    @Setter
    @Schema(name = "AuthLoginRequest")
    public static class LoginRequest {
        @NotBlank
        @Email
        @Size(max = 255)
        private String email;

        @NotBlank
        private String motDePasse;
    }

    @Getter
    @Setter
    @Schema(name = "AuthResponse")
    public static class AuthResponse {
        private String token;
        private Long userId;
        private String email;
        private String nom;
        private Role role;
        private Instant expiresAt;

        public AuthResponse(String token, Long userId, String email, String nom, Role role, Instant expiresAt) {
            this.token = token;
            this.userId = userId;
            this.email = email;
            this.nom = nom;
            this.role = role;
            this.expiresAt = expiresAt;
        }
    }

    @Getter
    @Setter
    @Schema(name = "AuthUserResponse")
    public static class UserResponse {
        private Long userId;
        private String email;
        private String nom;
        private Role role;

        public UserResponse(Long userId, String email, String nom, Role role) {
            this.userId = userId;
            this.email = email;
            this.nom = nom;
            this.role = role;
        }
    }
}
