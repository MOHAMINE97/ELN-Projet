package com.eln;

import com.eln.model.Enums.Role;
import com.eln.repository.UtilisateurRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.testcontainers.containers.PostgreSQLContainer;
// ⚠️ supprimés : import org.testcontainers.junit.jupiter.Container;
// ⚠️ supprimés : import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.UUID;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@AutoConfigureRestTestClient          // @Testcontainers supprimé
public abstract class AbstractIntegrationTest {

    protected static final ObjectMapper MAPPER = new ObjectMapper();
    protected static final String PASSWORD = "SecurePass123!";

    @Autowired
    protected RestTestClient restTestClient;

    @Autowired
    protected UtilisateurRepository utilisateurRepository;

    // Conteneur singleton : démarré une seule fois le conteneur PostgreSQL pour toute la JVM de tests,
    // arrêté automatiquement par Ryuk à la fin.
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16")
            .withDatabaseName("eln_db")
            .withUsername("test")
            .withPassword("test");

    static {
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    // ---------- Helpers réutilisables ----------

    /** Email unique : la base est partagée entre tous les tests de la JVM. */
    protected static String uniqueEmail(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8) + "@eln.com";
    }

    protected static String registerJson(String email, String password) {
        return """
                {"email":"%s","motDePasse":"%s","nom":"Testeur"}
                """.formatted(email, password);
    }

    protected static String loginJson(String email, String password) {
        return """
                {"email":"%s","motDePasse":"%s"}
                """.formatted(email, password);
    }

    protected void registerUser(String email, String password) {
        restTestClient.post()
                .uri("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .body(registerJson(email, password))
                .exchange()
                .expectStatus().isCreated();
    }

    protected String authenticate(String email, String password) {
        String json = restTestClient.post()
                .uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body(loginJson(email, password))
                .exchange()
                .expectStatus().isOk()
                .returnResult(String.class)
                .getResponseBody();
        return readField(json, "token");
    }

    /** Inscrit un utilisateur (TECHNICIEN) et renvoie son token. */
    protected String registerAndLogin(String email) {
        registerUser(email, PASSWORD);
        return authenticate(email, PASSWORD);
    }

    /**
     * Change le rôle directement en base (l'inscription force TECHNICIEN).
     * Le rôle est relu en base à chaque requête : le token déjà émis reste utilisable.
     */
    protected void promote(String email, Role role) {
        var utilisateur = utilisateurRepository.findByEmail(email).orElseThrow();
        utilisateur.setRole(role);
        utilisateurRepository.save(utilisateur);
    }

    protected long createEchantillon(String token, String reference) {
        String json = restTestClient.post()
                .uri("/api/echantillons")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"reference":"%s","materiau":"SiC","description":"test"}
                        """.formatted(reference))
                .exchange()
                .expectStatus().isCreated()
                .returnResult(String.class)
                .getResponseBody();
        return readJson(json).get("id").asLong();
    }

    protected static JsonNode readJson(String json) {
        try {
            return MAPPER.readTree(json);
        } catch (Exception e) {
            throw new RuntimeException("JSON illisible : " + json, e);
        }
    }

    protected static String readField(String json, String field) {
        return readJson(json).get(field).asText();
    }
}
