package com.rentify.maintenance.service;

import com.rentify.maintenance.client.*;
import com.rentify.maintenance.domain.*;
import com.rentify.maintenance.dto.*;
import com.rentify.maintenance.exception.*;
import com.rentify.maintenance.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

/** Tests unitaires Maintenance (services Flotte et Utilisateurs simulés par des mocks). */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class InterventionServiceTest {

    @Mock InterventionRepository repository;
    @Mock FlotteClient flotteClient;
    @Mock UtilisateurClient utilisateurClient;
    @Mock com.rentify.maintenance.event.EvenementPublisher publisher;
    @InjectMocks InterventionService service;

    private final InterventionRequest req = new InterventionRequest(1L, 2L, "Vidange",
            LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 11));

    private Intervention intervention(StatutIntervention statut) {
        Intervention i = new Intervention();
        i.setId(1L);
        i.setStatut(statut);
        return i;
    }

    private void remotesOk(String role, boolean actif) {
        when(flotteClient.trouver(1L)).thenReturn(new VehiculeDto(1L, "DISPONIBLE"));
        when(utilisateurClient.trouver(2L)).thenReturn(new UtilisateurDto(2L, role, actif));
        when(repository.save(any(Intervention.class))).thenAnswer(a -> {
            Intervention x = a.getArgument(0);
            x.setId(5L);
            return x;
        });
    }

    @Test
    void creer_ok_creeLaPeriodeDansFlotte() {
        remotesOk("AGENT", true);

        Intervention i = service.creer(req);

        assertEquals(StatutIntervention.PLANIFIEE, i.getStatut());
        verify(flotteClient).creerPeriode(any(PeriodeRequest.class));
    }

    @Test
    void creer_technicienClient_leve409() {
        remotesOk("CLIENT", true);

        assertThrows(ConflictException.class, () -> service.creer(req));
        verify(repository, never()).save(any());
    }

    @Test
    void creer_technicienDesactive_leve409() {
        remotesOk("AGENT", false);

        assertThrows(ConflictException.class, () -> service.creer(req));
    }

    @Test
    void creer_chevauchement_leve409SansAppelDistant() {
        when(repository.existeChevauchement(anyLong(), any(), any(), any(), anyLong())).thenReturn(true);

        assertThrows(ConflictException.class, () -> service.creer(req));
        verifyNoInteractions(flotteClient);
    }

    @Test
    void creer_datesInvalides_leve400() {
        InterventionRequest invalide = new InterventionRequest(1L, 2L, "Vidange",
                LocalDate.of(2026, 12, 11), LocalDate.of(2026, 12, 10));

        assertThrows(BadRequestException.class, () -> service.creer(invalide));
    }

    @Test
    void terminer_ok_enregistreCoutEtLiberleVehicule() {
        Intervention i = intervention(StatutIntervention.PLANIFIEE);
        when(repository.findById(1L)).thenReturn(Optional.of(i));
        when(repository.save(any(Intervention.class))).thenAnswer(a -> a.getArgument(0));

        Intervention r = service.terminer(1L, 150.0);

        assertEquals(StatutIntervention.TERMINEE, r.getStatut());
        assertEquals(150.0, r.getCout().doubleValue());
        verify(flotteClient).supprimerPeriode(1L);
    }

    @Test
    void terminer_coutNegatif_leve400() {
        when(repository.findById(1L)).thenReturn(Optional.of(intervention(StatutIntervention.PLANIFIEE)));
        assertThrows(BadRequestException.class, () -> service.terminer(1L, -5.0));
    }

    @Test
    void terminer_deuxFois_leve409() {
        when(repository.findById(1L)).thenReturn(Optional.of(intervention(StatutIntervention.TERMINEE)));
        assertThrows(ConflictException.class, () -> service.terminer(1L, 100.0));
        verifyNoInteractions(flotteClient);
    }

    @Test
    void statistiques_additionneLesCoutsDesInterventionsTerminees() {
        Intervention a = new Intervention();
        a.setVehiculeId(1L); a.setStatut(StatutIntervention.TERMINEE); a.setCout(120.0);
        Intervention b = new Intervention();
        b.setVehiculeId(1L); b.setStatut(StatutIntervention.TERMINEE); b.setCout(80.0);
        Intervention c = new Intervention();
        c.setVehiculeId(2L); c.setStatut(StatutIntervention.PLANIFIEE);
        when(repository.findAll()).thenReturn(java.util.List.of(a, b, c));

        StatistiquesMaintenanceResponse s = service.statistiques();

        assertEquals(3, s.total());
        assertEquals(200.0, s.coutTotal());
        assertEquals(100.0, s.coutMoyen());
        assertEquals(1L, s.vehiculeLePlusCouteux());
    }
}
