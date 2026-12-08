
package com.eln.service;

import com.eln.dto.EchantillonDTO;
import com.eln.dto.EtapeProcedeDTO;
import com.eln.dto.ResultatCaracterisationDTO;
import com.eln.exception.DuplicateResourceException;
import com.eln.exception.ResourceNotFoundException;
import com.eln.model.Echantillon;
import com.eln.model.Enums.Role;
import com.eln.model.EtapeProcede;
import com.eln.model.ResultatCaracterisation;
import com.eln.model.Utilisateur;
import com.eln.repository.EchantillonRepository;
import com.eln.repository.EtapeProcedeRepository;
import com.eln.repository.ResultatCaracterisationRepository;
import com.eln.repository.UtilisateurRepository;
import com.eln.security.UserPrincipal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class EchantillonServiceTest {

    @Mock
    private EchantillonRepository echantillonRepository;

    @Mock
    private UtilisateurRepository utilisateurRepository;

    @Mock
    private EtapeProcedeRepository etapeProcedeRepository;

    @Mock
    private ResultatCaracterisationRepository resultatRepository;

    @InjectMocks
    private EchantillonService service;

    // =====================================================
    // INITIALISATION
    // =====================================================

    private Echantillon echantillon;
    private Utilisateur proprietaire;

    @BeforeEach
    void setUp() {
        proprietaire = mock(Utilisateur.class);

        lenient().when(proprietaire.getId()).thenReturn(1L);
        lenient().when(proprietaire.getNom()).thenReturn("Mohamed");

        echantillon = creerEchantillon(1L, proprietaire);
    }

    private Echantillon creerEchantillon(
            Long id,
            Utilisateur proprietaire
    ) {
        Echantillon e = mock(Echantillon.class);

        lenient().when(e.getId()).thenReturn(id);
        lenient().when(e.getReference()).thenReturn("REF-001");
        lenient().when(e.getMateriau()).thenReturn("Silicium");
        lenient().when(e.getDescription()).thenReturn("Échantillon de test");
        lenient().when(e.getProprietaire()).thenReturn(proprietaire);

        lenient().when(e.getEtapes()).thenReturn(List.of());
        lenient().when(e.getResultats()).thenReturn(List.of());

        return e;
    }

    private UserPrincipal creerUtilisateur(Long id, Role role) {
        UserPrincipal utilisateur = mock(UserPrincipal.class);

        lenient().when(utilisateur.getId()).thenReturn(id);
        lenient().when(utilisateur.getRole()).thenReturn(role);

        return utilisateur;
    }

    private EchantillonDTO.CreateRequest creerRequest() {
        EchantillonDTO.CreateRequest request =
                mock(EchantillonDTO.CreateRequest.class);

        lenient().when(request.getReference()).thenReturn("REF-001");
        lenient().when(request.getMateriau()).thenReturn("Silicium");
        lenient().when(request.getDescription()).thenReturn("Échantillon de test");

        return request;
    }

    // =====================================================
    // TESTS : creer()
    // =====================================================

    @Test
    void creer_succes() {

        EchantillonDTO.CreateRequest request = creerRequest();

        when(echantillonRepository.existsByReference("REF-001"))
                .thenReturn(false);

        when(utilisateurRepository.findById(1L))
                .thenReturn(Optional.of(proprietaire));

        // L'échantillon sauvegardé est retourné par le repository.
        // On utilise un propriétaire null pour couvrir cette branche
        // dans toDetailResponse().
        Echantillon sauvegarde = creerEchantillon(1L, null);

        when(echantillonRepository.save(any(Echantillon.class)))
                .thenReturn(sauvegarde);

        EchantillonDTO.DetailResponse response =
                service.creer(request, 1L);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("REF-001", response.getReference());
        assertEquals("Silicium", response.getMateriau());
        assertNull(response.getProprietaireNom());

        verify(echantillonRepository).save(any(Echantillon.class));
    }

    @Test
    void creer_echec_siReferenceExisteDeja() {

        EchantillonDTO.CreateRequest request = creerRequest();

        when(echantillonRepository.existsByReference("REF-001"))
                .thenReturn(true);

        assertThrows(
                DuplicateResourceException.class,
                () -> service.creer(request, 1L)
        );

        verify(utilisateurRepository, never()).findById(any());
        verify(echantillonRepository, never()).save(any());
    }

    @Test
    void creer_echec_siProprietaireIntrouvable() {

        EchantillonDTO.CreateRequest request = creerRequest();

        when(echantillonRepository.existsByReference("REF-001"))
                .thenReturn(false);

        when(utilisateurRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> service.creer(request, 99L)
        );

        verify(echantillonRepository, never()).save(any());
    }

    // =====================================================
    // TESTS : listerTous()
    // =====================================================

    @Test
    void listerTous_retourneListeVide() {

        var pageable = PageRequest.of(0, 20);
        when(echantillonRepository.findAll(pageable))
                .thenReturn(new PageImpl<>(List.of(), pageable, 0));

        Page<EchantillonDTO.SummaryResponse> result =
                service.listerTous(pageable);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void listerTous_retourneListeRemplie() {

        // Premier échantillon : propriétaire présent.
        Echantillon premier = creerEchantillon(1L, proprietaire);

        // Deuxième échantillon : propriétaire absent.
        Echantillon deuxieme = creerEchantillon(2L, null);

        var pageable = PageRequest.of(0, 20);
        when(echantillonRepository.findAll(pageable))
                .thenReturn(new PageImpl<>(List.of(premier, deuxieme), pageable, 2));

        Page<EchantillonDTO.SummaryResponse> result =
                service.listerTous(pageable);

        assertEquals(2, result.getContent().size());

        assertEquals("REF-001", result.getContent().get(0).getReference());
        assertEquals("Mohamed", result.getContent().get(0).getProprietaireNom());

        assertNull(result.getContent().get(1).getProprietaireNom());
    }

    // =====================================================
    // TESTS : listerParProprietaire()
    // =====================================================

    @Test
    void listerParProprietaire_retourneListeVide() {

        var pageable = PageRequest.of(0, 20);
        when(echantillonRepository.findByProprietaireId(1L, pageable))
                .thenReturn(new PageImpl<>(List.of(), pageable, 0));

        Page<EchantillonDTO.SummaryResponse> result =
                service.listerParProprietaire(1L, pageable);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void listerParProprietaire_retourneListeRemplie() {

        var pageable = PageRequest.of(0, 20);
        when(echantillonRepository.findByProprietaireId(1L, pageable))
                .thenReturn(new PageImpl<>(List.of(echantillon), pageable, 1));

        Page<EchantillonDTO.SummaryResponse> result =
                service.listerParProprietaire(1L, pageable);

        assertEquals(1, result.getContent().size());
        assertEquals("REF-001", result.getContent().get(0).getReference());
        assertEquals("Mohamed", result.getContent().get(0).getProprietaireNom());
    }

    // =====================================================
    // TESTS : obtenirDetail()
    // =====================================================

    @Test
    void obtenirDetail_succes() {

        UserPrincipal utilisateur =
                creerUtilisateur(99L, Role.ADMIN);

        when(echantillonRepository.findById(1L))
                .thenReturn(Optional.of(echantillon));

        EchantillonDTO.DetailResponse response =
                service.obtenirDetail(1L, utilisateur);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("REF-001", response.getReference());
        assertEquals("Mohamed", response.getProprietaireNom());

        assertNotNull(response.getEtapes());
        assertNotNull(response.getResultats());
    }

    @Test
    void obtenirDetail_echec_siEchantillonIntrouvable() {

        UserPrincipal utilisateur =
                creerUtilisateur(1L, Role.TECHNICIEN);

        when(echantillonRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> service.obtenirDetail(99L, utilisateur)
        );
    }

    @Test
    void obtenirDetail_echec_siAccesRefuse() {

        UserPrincipal utilisateur =
                creerUtilisateur(99L, Role.TECHNICIEN);

        when(echantillonRepository.findById(1L))
                .thenReturn(Optional.of(echantillon));

        assertThrows(
                AccessDeniedException.class,
                () -> service.obtenirDetail(1L, utilisateur)
        );
    }

    // =====================================================
    // TESTS : verifierAcces()
    // =====================================================

    @Test
    void verifierAcces_autoriseAdmin() {

        UserPrincipal utilisateur =
                creerUtilisateur(99L, Role.ADMIN);

        when(echantillonRepository.findById(1L))
                .thenReturn(Optional.of(echantillon));

        assertDoesNotThrow(
                () -> service.obtenirDetail(1L, utilisateur)
        );
    }

    @Test
    void verifierAcces_autoriseChercheur() {

        UserPrincipal utilisateur =
                creerUtilisateur(99L, Role.CHERCHEUR);

        when(echantillonRepository.findById(1L))
                .thenReturn(Optional.of(echantillon));

        assertDoesNotThrow(
                () -> service.obtenirDetail(1L, utilisateur)
        );
    }

    @Test
    void verifierAcces_autoriseProprietaireTechnicien() {

        UserPrincipal utilisateur =
                creerUtilisateur(1L, Role.TECHNICIEN);

        when(echantillonRepository.findById(1L))
                .thenReturn(Optional.of(echantillon));

        assertDoesNotThrow(
                () -> service.obtenirDetail(1L, utilisateur)
        );
    }

    @Test
    void verifierAcces_refuseTechnicienNonProprietaire() {

        UserPrincipal utilisateur =
                creerUtilisateur(99L, Role.TECHNICIEN);

        when(echantillonRepository.findById(1L))
                .thenReturn(Optional.of(echantillon));

        assertThrows(
                AccessDeniedException.class,
                () -> service.obtenirDetail(1L, utilisateur)
        );
    }

    // =====================================================
    // TESTS : ajouterEtape()
    // =====================================================

    @Test
    void ajouterEtape_succes() {

        UserPrincipal utilisateur =
                creerUtilisateur(1L, Role.TECHNICIEN);

        EtapeProcedeDTO.Request request =
                mock(EtapeProcedeDTO.Request.class);

        EtapeProcede sauvegarde = mock(EtapeProcede.class);

        when(echantillonRepository.findById(1L))
                .thenReturn(Optional.of(echantillon));

        when(etapeProcedeRepository.save(any(EtapeProcede.class)))
                .thenReturn(sauvegarde);

        EtapeProcedeDTO.Response response =
                service.ajouterEtape(1L, request, utilisateur);

        assertNotNull(response);

        verify(etapeProcedeRepository).save(any(EtapeProcede.class));
    }

    @Test
    void ajouterEtape_echec_siEchantillonIntrouvable() {

        UserPrincipal utilisateur =
                creerUtilisateur(1L, Role.TECHNICIEN);

        EtapeProcedeDTO.Request request =
                mock(EtapeProcedeDTO.Request.class);

        when(echantillonRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> service.ajouterEtape(99L, request, utilisateur)
        );

        verifyNoInteractions(etapeProcedeRepository);
    }

    @Test
    void ajouterEtape_echec_siAccesRefuse() {

        UserPrincipal utilisateur =
                creerUtilisateur(99L, Role.TECHNICIEN);

        EtapeProcedeDTO.Request request =
                mock(EtapeProcedeDTO.Request.class);

        when(echantillonRepository.findById(1L))
                .thenReturn(Optional.of(echantillon));

        assertThrows(
                AccessDeniedException.class,
                () -> service.ajouterEtape(1L, request, utilisateur)
        );

        verifyNoInteractions(etapeProcedeRepository);
    }

    // =====================================================
    // TESTS : ajouterResultat()
    // =====================================================

    @Test
    void ajouterResultat_succes() {

        UserPrincipal utilisateur =
                creerUtilisateur(1L, Role.TECHNICIEN);

        ResultatCaracterisationDTO.Request request =
                mock(ResultatCaracterisationDTO.Request.class);

        ResultatCaracterisation sauvegarde =
                mock(ResultatCaracterisation.class);

        when(echantillonRepository.findById(1L))
                .thenReturn(Optional.of(echantillon));

        when(resultatRepository.save(any(ResultatCaracterisation.class)))
                .thenReturn(sauvegarde);

        ResultatCaracterisationDTO.Response response =
                service.ajouterResultat(1L, request, utilisateur);

        assertNotNull(response);

        verify(resultatRepository).save(
                any(ResultatCaracterisation.class)
        );
    }

    @Test
    void ajouterResultat_echec_siEchantillonIntrouvable() {

        UserPrincipal utilisateur =
                creerUtilisateur(1L, Role.TECHNICIEN);

        ResultatCaracterisationDTO.Request request =
                mock(ResultatCaracterisationDTO.Request.class);

        when(echantillonRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> service.ajouterResultat(99L, request, utilisateur)
        );

        verifyNoInteractions(resultatRepository);
    }

    @Test
    void ajouterResultat_echec_siAccesRefuse() {

        UserPrincipal utilisateur =
                creerUtilisateur(99L, Role.TECHNICIEN);

        ResultatCaracterisationDTO.Request request =
                mock(ResultatCaracterisationDTO.Request.class);

        when(echantillonRepository.findById(1L))
                .thenReturn(Optional.of(echantillon));

        assertThrows(
                AccessDeniedException.class,
                () -> service.ajouterResultat(1L, request, utilisateur)
        );

        verifyNoInteractions(resultatRepository);
    }

    // =====================================================
    // TESTS : supprimer()
    // =====================================================

    @Test
    void supprimer_succes() {

        when(echantillonRepository.existsById(1L))
                .thenReturn(true);

        assertDoesNotThrow(
                () -> service.supprimer(1L)
        );

        verify(echantillonRepository).deleteById(1L);
    }

    @Test
    void supprimer_echec_siEchantillonIntrouvable() {

        when(echantillonRepository.existsById(99L))
                .thenReturn(false);

        assertThrows(
                ResourceNotFoundException.class,
                () -> service.supprimer(99L)
        );

        verify(echantillonRepository, never()).deleteById(any());
    }
}
