package com.eln.integration;

import com.eln.AbstractIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class SecurityErrorResponseIntegrationTest extends AbstractIntegrationTest {

    @Test
    @DisplayName("Requête protégée sans token -> erreur JSON homogène 401")
    void unauthenticatedRequestHasStandardErrorBody() {
        restTestClient.get()
                .uri("/api/echantillons/mine")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_JSON)
                .expectBody()
                .jsonPath("$.timestamp").isNotEmpty()
                .jsonPath("$.status").isEqualTo(401)
                .jsonPath("$.error").isEqualTo("Unauthorized")
                .jsonPath("$.message").isEqualTo("Authentification requise");
    }

    @Test
    @DisplayName("GET /api/auth/me sans token -> erreur JSON homogène 401")
    void currentUserRequiresAuthentication() {
        restTestClient.get()
                .uri("/api/auth/me")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_JSON)
                .expectBody()
                .jsonPath("$.status").isEqualTo(401)
                .jsonPath("$.message").isEqualTo("Authentification requise");
    }

    @Test
    @DisplayName("Token JWT invalide -> erreur JSON homogène 401")
    void invalidTokenHasStandardErrorBody() {
        restTestClient.get()
                .uri("/api/echantillons/mine")
                .header("Authorization", "Bearer invalid-token")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_JSON)
                .expectBody()
                .jsonPath("$.timestamp").isNotEmpty()
                .jsonPath("$.status").isEqualTo(401)
                .jsonPath("$.error").isEqualTo("Unauthorized")
                .jsonPath("$.message").isEqualTo("Authentification requise");
    }

    @Test
    @DisplayName("Identifiants invalides -> erreur JSON homogène 401")
    void invalidCredentialsHaveStandardErrorBody() {
        restTestClient.post()
                .uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body(loginJson(uniqueEmail("bad-credentials"), "WrongPassword123"))
                .exchange()
                .expectStatus().isUnauthorized()
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_JSON)
                .expectBody()
                .jsonPath("$.timestamp").isNotEmpty()
                .jsonPath("$.status").isEqualTo(401)
                .jsonPath("$.error").isEqualTo("Unauthorized")
                .jsonPath("$.message").isEqualTo("Email ou mot de passe incorrect");
    }

    @Test
    @DisplayName("Rôle insuffisant sur un endpoint protégé -> erreur JSON homogène 403")
    void insufficientRoleHasStandardErrorBody() {
        String token = registerAndLogin(uniqueEmail("forbidden-role"));

        restTestClient.get()
                .uri("/api/echantillons")
                .header("Authorization", "Bearer " + token)
                .exchange()
                .expectStatus().isForbidden()
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_JSON)
                .expectBody()
                .jsonPath("$.timestamp").isNotEmpty()
                .jsonPath("$.status").isEqualTo(403)
                .jsonPath("$.error").isEqualTo("Forbidden")
                .jsonPath("$.message").isEqualTo("Accès refusé");
    }

    @Test
    @DisplayName("Accès refusé au niveau métier -> même corps d'erreur 403")
    void deniedSampleAccessHasStandardErrorBody() {
        String ownerToken = registerAndLogin(uniqueEmail("sample-owner"));
        String otherToken = registerAndLogin(uniqueEmail("sample-reader"));
        long sampleId = createEchantillon(ownerToken, "REF-SEC-" + uniqueEmail("sample"));

        restTestClient.get()
                .uri("/api/echantillons/" + sampleId)
                .header("Authorization", "Bearer " + otherToken)
                .exchange()
                .expectStatus().isForbidden()
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_JSON)
                .expectBody()
                .jsonPath("$.timestamp").isNotEmpty()
                .jsonPath("$.status").isEqualTo(403)
                .jsonPath("$.error").isEqualTo("Forbidden")
                .jsonPath("$.message").isEqualTo("Accès refusé");
    }
}
