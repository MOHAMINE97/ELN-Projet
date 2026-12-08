package com.eln.integration;

import com.eln.AbstractIntegrationTest;
import com.eln.model.Enums.Role;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class EchantillonPaginationIntegrationTest extends AbstractIntegrationTest {

    @Test
    @DisplayName("GET /mine retourne les pages avec leurs métadonnées")
    void mineReturnsPagedResults() {
        String token = registerAndLogin(uniqueEmail("pagination-mine"));
        createSamples(token, 3);

        var firstPage = restTestClient.get()
                .uri("/api/echantillons/mine?page=0&size=2")
                .header("Authorization", "Bearer " + token)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content.length()").isEqualTo(2)
                .jsonPath("$.page.number").isEqualTo(0)
                .jsonPath("$.page.size").isEqualTo(2)
                .jsonPath("$.page.totalElements").isEqualTo(3)
                .jsonPath("$.page.totalPages").isEqualTo(2)
                .returnResult()
                .getResponseBody();
        assertThat(firstPage).isNotNull();

        restTestClient.get()
                .uri("/api/echantillons/mine?page=1&size=2")
                .header("Authorization", "Bearer " + token)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content.length()").isEqualTo(1)
                .jsonPath("$.page.number").isEqualTo(1)
                .jsonPath("$.page.totalElements").isEqualTo(3);
    }

    @Test
    @DisplayName("GET / retourne des pages aux chercheurs et limite taille par défaut et maximum")
    void globalListUsesDefaultAndMaximumPageSizes() {
        String email = uniqueEmail("pagination-global");
        String token = registerAndLogin(email);
        promote(email, Role.CHERCHEUR);
        createSamples(token, 1);

        restTestClient.get()
                .uri("/api/echantillons")
                .header("Authorization", "Bearer " + token)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content.length()").isNotEmpty()
                .jsonPath("$.page.number").isEqualTo(0)
                .jsonPath("$.page.size").isEqualTo(20)
                .jsonPath("$.page.totalElements").isNotEmpty();

        restTestClient.get()
                .uri("/api/echantillons?page=0&size=500")
                .header("Authorization", "Bearer " + token)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.page.size").isEqualTo(100);
    }

    private void createSamples(String token, int count) {
        for (int i = 0; i < count; i++) {
            createEchantillon(token, "PAGE-" + UUID.randomUUID());
        }
    }
}
