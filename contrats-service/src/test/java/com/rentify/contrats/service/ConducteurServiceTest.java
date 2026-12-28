package com.rentify.contrats.service;

import com.rentify.contrats.client.*;
import com.rentify.contrats.domain.*;
import com.rentify.contrats.dto.*;
import com.rentify.contrats.exception.*;
import com.rentify.contrats.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Tests unitaires : ajout d'un conducteur (service Utilisateurs simulé par un mock). */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ConducteurServiceTest {

    @Mock ConducteurRepository repository;
    @Mock ContratRepository contratRepository;
    @Mock UtilisateurClient utilisateurClient;
    @InjectMocks ConducteurService service;

    private final ConducteurRequest req = new ConducteurRequest(1L, 10L, true);

    private void utilisateurOk(boolean actif, boolean permisValide) {
        when(contratRepository.existsById(1L)).thenReturn(true);
        when(utilisateurClient.trouver(10L)).thenReturn(new UtilisateurDto(10L, "CLIENT", actif));
        when(utilisateurClient.permis(10L)).thenReturn(new PermisDto(3L, "P-123", permisValide));
        when(repository.save(any(Conducteur.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void creer_ok_reprendLeNumeroDePermis() {
        utilisateurOk(true, true);

        Conducteur c = service.creer(req);

        assertEquals("P-123", c.getNumeroPermis());
        assertTrue(c.getPrincipal());
    }

    @Test
    void creer_permisExpire_leve409() {
        utilisateurOk(true, false);

        assertThrows(ConflictException.class, () -> service.creer(req));
        verify(repository, never()).save(any());
    }

    @Test
    void creer_compteDesactive_leve409() {
        utilisateurOk(false, true);

        assertThrows(ConflictException.class, () -> service.creer(req));
    }

    @Test
    void creer_deuxiemePrincipal_leve409() {
        utilisateurOk(true, true);
        when(repository.existsByContratIdAndPrincipalTrue(1L)).thenReturn(true);

        assertThrows(ConflictException.class, () -> service.creer(req));
        verify(repository, never()).save(any());
    }

    @Test
    void creer_contratInconnu_leve404() {
        when(contratRepository.existsById(1L)).thenReturn(false);

        assertThrows(NotFoundException.class, () -> service.creer(req));
    }
}
