package com.eln.integration;

import com.eln.AbstractIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

class CorsIntegrationTest extends AbstractIntegrationTest {

    private static final String ORIGINE_FRONT = "http://localhost:4200";

    @Test
    @DisplayName("Preflight depuis le front Angular -> autorisé, sans token")
    void preflightFromAngularIsAllowed() {
        restTestClient.method(HttpMethod.OPTIONS)
            .uri("/api/echantillons")
            .header("Origin", ORIGINE_FRONT)
            .header("Access-Control-Request-Method", "POST")
            .header("Access-Control-Request-Headers", "authorization,content-type")
            .exchange()
            .expectStatus().isOk()
            .expectHeader().valueEquals("Access-Control-Allow-Origin", ORIGINE_FRONT);
    }

    @Test
    @DisplayName("Preflight depuis une origine inconnue -> refusé (403)")
    void preflightFromUnknownOriginIsRejected() {
        restTestClient.method(HttpMethod.OPTIONS)
            .uri("/api/echantillons")
            .header("Origin", "http://site-inconnu.example")
            .header("Access-Control-Request-Method", "GET")
            .exchange()
            .expectStatus().isForbidden();
    }

    @Test
    @DisplayName("Un 401 porte aussi les en-têtes CORS (le front peut le lire)")
    void unauthorizedResponseCarriesCorsHeaders() {
        restTestClient.get()
            .uri("/api/echantillons/mine")
            .header("Origin", ORIGINE_FRONT)
            .exchange()
            .expectStatus().isUnauthorized()
            .expectHeader().valueEquals("Access-Control-Allow-Origin", ORIGINE_FRONT);
    }
}
