package com.eln.integration;

import com.eln.AbstractIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class ErrorHandlingIntegrationTest extends AbstractIntegrationTest {

    @Test
    @DisplayName("URL inexistante -> 404 au format de l'application")
    void unknownUrlReturns404() {
        String token = registerAndLogin(uniqueEmail("notfound"));

        restTestClient.get()
                .uri("/api/n-existe-pas")
                .header("Authorization", "Bearer " + token)
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.status").isEqualTo(404)
                .jsonPath("$.message").isEqualTo("Ressource introuvable");
    }

    @Test
    @DisplayName("Id non numérique -> 400 et non 500")
    void nonNumericIdReturns400() {
        String token = registerAndLogin(uniqueEmail("badid"));

        restTestClient.get()
                .uri("/api/echantillons/abc")
                .header("Authorization", "Bearer " + token)
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    @DisplayName("Mauvaise méthode HTTP -> 405")
    void wrongMethodReturns405() {
        restTestClient.put()
                .uri("/api/auth/login")
                .exchange()
                .expectStatus().isEqualTo(405)
                .expectBody()
                .jsonPath("$.status").isEqualTo(405);
    }

    @Test
    @DisplayName("Content-Type non supporté -> 415")
    void unsupportedMediaTypeReturns415() {
        restTestClient.post()
                .uri("/api/auth/login")
                .contentType(MediaType.TEXT_PLAIN)
                .body("texte brut")
                .exchange()
                .expectStatus().isEqualTo(415);
    }

    @Test
    @DisplayName("Validation : la réponse garde la clé 'erreurs'")
    void validationErrorKeepsErrorsMap() {
        restTestClient.post()
                .uri("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .body(registerJson(uniqueEmail("short"), "abc"))
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.erreurs").isNotEmpty();
    }
}