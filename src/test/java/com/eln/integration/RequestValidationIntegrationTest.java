package com.eln.integration;

import com.eln.AbstractIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.util.UUID;

class RequestValidationIntegrationTest extends AbstractIntegrationTest {

    @Test
    @DisplayName("Champs utilisateur et échantillon de plus de 255 caractères -> 400")
    void rejectsStringsLongerThanVarcharColumns() {
        String longValue = "x".repeat(256);
        String longEmail = "user-" + UUID.randomUUID() + "-" + "x".repeat(230) + "@example.com";

        assertValidationError(
                restTestClient.post().uri("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .body("""
                                {"email":"%s","motDePasse":"SecurePass123!","nom":"Test"}
                                """.formatted(longEmail)).exchange(),
                "email");
        assertValidationError(
                restTestClient.post().uri("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .body("""
                                {"email":"%s","motDePasse":"SecurePass123!","nom":"%s"}
                                """.formatted(uniqueEmail("long-name"), longValue)).exchange(),
                "nom");

        String token = registerAndLogin(uniqueEmail("long-sample"));
        assertAuthenticatedValidationError(token,
                """
                        {"reference":"%s","materiau":"SiC"}
                        """.formatted(longValue), "reference");
        assertAuthenticatedValidationError(token,
                """
                        {"reference":"%s","materiau":"%s"}
                        """.formatted("REF-" + UUID.randomUUID(), longValue), "materiau");
        assertAuthenticatedValidationError(token,
                """
                        {"reference":"%s","materiau":"SiC","description":"%s"}
                        """.formatted("REF-" + UUID.randomUUID(), longValue), "description");
    }

    @Test
    @DisplayName("Durée nulle/négative ou pression nulle/négative -> 400")
    void rejectsNonPositiveProcessMeasurements() {
        String token = registerAndLogin(uniqueEmail("invalid-process"));
        long sampleId = createEchantillon(token, "REF-" + UUID.randomUUID());

        assertStepValidationError(token, sampleId, """
                {"type":"RECUIT","dateExecution":"2026-09-19T10:00:00","dureeMinutes":0}
                """, "dureeMinutes");
        assertStepValidationError(token, sampleId, """
                {"type":"RECUIT","dateExecution":"2026-09-19T10:00:00","dureeMinutes":-1}
                """, "dureeMinutes");
        assertStepValidationError(token, sampleId, """
                {"type":"GRAVURE_PLASMA","dateExecution":"2026-09-19T10:00:00","pressionMbar":0}
                """, "pressionMbar");
        assertStepValidationError(token, sampleId, """
                {"type":"GRAVURE_PLASMA","dateExecution":"2026-09-19T10:00:00","pressionMbar":-0.1}
                """, "pressionMbar");
    }

    @Test
    @DisplayName("Unité et chemin de fichier de plus de 255 caractères -> 400")
    void rejectsOversizedCharacterizationStrings() {
        String token = registerAndLogin(uniqueEmail("long-result"));
        long sampleId = createEchantillon(token, "REF-" + UUID.randomUUID());
        String longValue = "x".repeat(256);

        assertResultValidationError(token, sampleId, """
                {"type":"EPAISSEUR","dateMesure":"2026-09-19T14:00:00","unite":"%s"}
                """.formatted(longValue), "unite");
        assertResultValidationError(token, sampleId, """
                {"type":"EPAISSEUR","dateMesure":"2026-09-19T14:00:00","cheminFichierBrut":"%s"}
                """.formatted(longValue), "cheminFichierBrut");
    }

    private void assertAuthenticatedValidationError(String token, String payload, String field) {
        assertValidationError(restTestClient.post()
                .uri("/api/echantillons")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .exchange(), field);
    }

    private void assertStepValidationError(String token, long sampleId, String payload, String field) {
        assertValidationError(restTestClient.post()
                .uri("/api/echantillons/" + sampleId + "/etapes")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .exchange(), field);
    }

    private void assertResultValidationError(String token, long sampleId, String payload, String field) {
        assertValidationError(restTestClient.post()
                .uri("/api/echantillons/" + sampleId + "/resultats")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .exchange(), field);
    }

    private void assertValidationError(RestTestClient.ResponseSpec response, String field) {
        response.expectStatus().isBadRequest()
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_JSON)
                .expectBody()
                .jsonPath("$.status").isEqualTo(400)
                .jsonPath("$.error").isEqualTo("Bad Request")
                .jsonPath("$.message").isEqualTo("Validation échouée")
                .jsonPath("$.erreurs." + field).isNotEmpty();
    }
}
