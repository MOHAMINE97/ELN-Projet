
package com.eln.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtAuthenticationFilterTest {

    private JwtService jwtService;
    private CustomUserDetailsService userDetailsService;
    private JwtAuthenticationFilter filter;

    private HttpServletRequest request;
    private HttpServletResponse response;
    private FilterChain filterChain;

    @BeforeEach
    void setUp() {
        jwtService = mock(JwtService.class);
        userDetailsService = mock(CustomUserDetailsService.class);

        filter = new JwtAuthenticationFilter(jwtService, userDetailsService);

        request = mock(HttpServletRequest.class);
        response = mock(HttpServletResponse.class);
        filterChain = mock(FilterChain.class);

        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void executerFiltre() throws ServletException, IOException {
        filter.doFilter(request, response, filterChain);
    }

    @Test
    void neFiltrePas_siHeaderAuthorizationAbsent()
            throws ServletException, IOException {

        when(request.getHeader("Authorization")).thenReturn(null);

        executerFiltre();

        verify(filterChain).doFilter(request, response);
        verifyNoInteractions(jwtService, userDetailsService);
    }

    @Test
    void neFiltrePas_siHeaderSansBearer()
            throws ServletException, IOException {

        when(request.getHeader("Authorization")).thenReturn("Basic abc123");

        executerFiltre();

        verify(filterChain).doFilter(request, response);
        verifyNoInteractions(jwtService, userDetailsService);
    }

    @Test
    void authentifieUtilisateur_siTokenValide()
            throws ServletException, IOException {

        UserDetails user = User.withUsername("admin@labo.fr")
                .password("password")
                .roles("ADMIN")
                .build();
        when(request.getHeader("Authorization")).thenReturn("Bearer token-valide");
        when(jwtService.extraireEmail("token-valide")).thenReturn("admin@labo.fr");
        when(userDetailsService.loadUserByUsername("admin@labo.fr")).thenReturn(user);
        when(jwtService.estValide("token-valide", user)).thenReturn(true);

        executerFiltre();

        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
        assertEquals("admin@labo.fr",
                SecurityContextHolder.getContext().getAuthentication().getName());

        verify(filterChain).doFilter(request, response);
    }

    @Test
    void neAuthentifiePas_siTokenInvalide()
            throws ServletException, IOException {

        UserDetails user = User.withUsername("admin@labo.fr")
                .password("password")
                .roles("ADMIN")
                .build();
        when(request.getHeader("Authorization")).thenReturn("Bearer token-invalide");
        when(jwtService.extraireEmail("token-invalide")).thenReturn("admin@labo.fr");
        when(userDetailsService.loadUserByUsername("admin@labo.fr")).thenReturn(user);
        when(jwtService.estValide("token-invalide", user)).thenReturn(false);

        executerFiltre();

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void neChargePasUtilisateur_siEmailNull() throws ServletException, IOException {

        when(request.getHeader("Authorization")).thenReturn("Bearer token-sans-email");
        when(jwtService.extraireEmail("token-sans-email")).thenReturn(null);  // ← null, PAS d'exception

        executerFiltre();

        // On vérifie qu'on ne charge aucun utilisateur et qu'on continue la chaîne
        verifyNoInteractions(userDetailsService);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void gereErreur_siExtractionDuTokenEchoue()
            throws ServletException, IOException {

        when(request.getHeader("Authorization")).thenReturn("Bearer token-invalide");
        when(jwtService.extraireEmail("token-invalide"))
                .thenThrow(new IllegalArgumentException("Token invalide"));

        executerFiltre();

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void neAuthentifiePas_siUtilisateurDuTokenNExistePlus()
            throws ServletException, IOException {
        when(request.getHeader("Authorization")).thenReturn("Bearer token-utilisateur-inconnu");
        when(jwtService.extraireEmail("token-utilisateur-inconnu")).thenReturn("supprime@labo.fr");
        when(userDetailsService.loadUserByUsername("supprime@labo.fr"))
                .thenThrow(new UsernameNotFoundException("Utilisateur introuvable"));

        executerFiltre();

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void propageErreurAccesBaseAuLieuDeLaTransformerEnTokenInvalide()
            throws ServletException, IOException {
        when(request.getHeader("Authorization")).thenReturn("Bearer token-valide");
        when(jwtService.extraireEmail("token-valide")).thenReturn("admin@labo.fr");
        when(userDetailsService.loadUserByUsername("admin@labo.fr"))
                .thenThrow(new DataAccessResourceFailureException("Base indisponible"));

        assertThrows(DataAccessResourceFailureException.class, this::executerFiltre);
        verify(filterChain, never()).doFilter(request, response);
    }


    @Test
    void neReauthentifiePas_siUtilisateurDejaAuthentifie()
            throws ServletException, IOException {

        // Arrange : un utilisateur est déjà authentifié
        UsernamePasswordAuthenticationToken authenticationExistante =
                new UsernamePasswordAuthenticationToken(
                        "utilisateur-deja-authentifie",
                        null,
                        java.util.Collections.emptyList()
                );

        SecurityContextHolder.getContext()
                .setAuthentication(authenticationExistante);

        when(request.getHeader("Authorization"))
                .thenReturn("Bearer token-valide");

        // Act
        executerFiltre();

        // Assert : aucune nouvelle authentification
        assertSame(
                authenticationExistante,
                SecurityContextHolder.getContext().getAuthentication()
        );

        // Aucun chargement supplémentaire de l'utilisateur
        verifyNoInteractions(jwtService, userDetailsService);

        // La chaîne continue normalement
        verify(filterChain).doFilter(request, response);
    }

}
