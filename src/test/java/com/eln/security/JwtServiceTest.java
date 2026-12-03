
package com.eln.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtService jwtService;

    private static final String SECRET =
            "ma-cle-secrete-de-test-de-32-caracteres-minimum";

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();

        ReflectionTestUtils.setField(jwtService, "secret", SECRET);
        ReflectionTestUtils.setField(jwtService, "expirationMs", 86400000L);
    }

    @Test
    void estValide_retourneTrue_siTokenValide() {
        UserDetails user = User.withUsername("admin@labo.fr")
                .password("password")
                .roles("ADMIN")
                .build();

        String token = jwtService.genererToken(user);

        assertTrue(jwtService.estValide(token, user));
    }

    @Test
    void estValide_retourneFalse_siEmailDifferent() {
        UserDetails user = User.withUsername("admin@labo.fr")
                .password("password")
                .roles("ADMIN")
                .build();

        UserDetails autreUtilisateur = User.withUsername("technicien@labo.fr")
                .password("password")
                .roles("TECHNICIEN")
                .build();

        String token = jwtService.genererToken(user);

        assertFalse(jwtService.estValide(token, autreUtilisateur));
    }

    @Test
    void estValide_retourneFalse_siTokenExpire() {
        UserDetails user = User.withUsername("admin@labo.fr")
                .password("password")
                .roles("ADMIN")
                .build();

        // On configure une durée de validité négative pour créer
        // immédiatement un token expiré.
        ReflectionTestUtils.setField(jwtService, "expirationMs", -1000L);

        String token = jwtService.genererToken(user);

        assertFalse(jwtService.estValide(token, user));
    }
}
