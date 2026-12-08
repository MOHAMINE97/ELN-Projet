package com.eln.integration;

import com.eln.AbstractIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class OpenApiIntegrationTest extends AbstractIntegrationTest {

    @Test
    @DisplayName("OpenAPI publie le serveur local et des schémas DTO distincts")
    void publishesAccurateServerAndSchemaNames() {
        restTestClient.get()
                .uri("/v3/api-docs/public")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.servers[0].url").isEqualTo("http://localhost:8081")
                .jsonPath("$.components.schemas.EchantillonSummaryResponse").exists()
                .jsonPath("$.components.schemas.EchantillonDetailResponse").exists()
                .jsonPath("$.components.schemas.ResultatCaracterisationRequest").exists()
                .jsonPath("$.components.schemas.ResultatCaracterisationResponse").exists()
                .jsonPath("$.components.schemas.AuthRegisterRequest").exists()
                .jsonPath("$.components.schemas.AuthLoginRequest").exists()
                .jsonPath("$.components.schemas.AuthUserResponse").exists()
                .jsonPath("$.components.schemas.AuthResponse.properties.expiresAt").exists()
                .jsonPath("$.paths['/api/auth/me'].get.security[0].bearerAuth").exists();
    }
}
