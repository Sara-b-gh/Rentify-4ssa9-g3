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

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Tests unitaires de la logique métier Contrats (service Réservation simulé par un mock). */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ContratServiceTest {

    @Mock ContratRepository repository;
    @Mock ReservationClient reservationClient;
    @Mock com.rentify.contrats.event.EvenementPublisher publisher;
    @InjectMocks ContratService service;

    private final LocalDate debut = LocalDate.of(2026, 12, 1);
    private final LocalDate fin = LocalDate.of(2026, 12, 5);

    private Contrat contrat() {
        Contrat c = new Contrat();
        c.setId(1L);
        c.setKmDepart(12000);
        c.setStatut(StatutContrat.EN_COURS);
        return c;
    }

    @Test
    void creer_ok_reprendLesDonneesDeLaReservation() {
        when(repository.existsByReservationId(1L)).thenReturn(false);
        when(reservationClient.trouver(1L)).thenReturn(new ReservationDto(1L, 9L, 5L, debut, fin, "CONFIRMEE"));
        when(repository.save(any(Contrat.class))).thenAnswer(i -> i.getArgument(0));

        Contrat c = service.creer(new ContratRequest(1L, 12000));

        assertEquals(9L, c.getClientId().longValue());
        assertEquals(5L, c.getVehiculeId().longValue());
        assertEquals(debut, c.getDateDebut());
        assertEquals(StatutContrat.EN_COURS, c.getStatut());
    }

    @Test
    void creer_reservationNonConfirmee_leve409() {
        when(reservationClient.trouver(1L)).thenReturn(new ReservationDto(1L, 9L, 5L, debut, fin, "ANNULEE"));

        assertThrows(ConflictException.class, () -> service.creer(new ContratRequest(1L, 12000)));
        verify(repository, never()).save(any());
    }

    @Test
    void creer_reservationDejaUtilisee_leve409SansAppelDistant() {
        when(repository.existsByReservationId(1L)).thenReturn(true);

        assertThrows(ConflictException.class, () -> service.creer(new ContratRequest(1L, 12000)));
        verifyNoInteractions(reservationClient);
    }

    @Test
    void cloturer_ok_enregistreKmRetour() {
        Contrat c = contrat();
        when(repository.findById(1L)).thenReturn(Optional.of(c));
        when(repository.save(any(Contrat.class))).thenAnswer(i -> i.getArgument(0));

        Contrat r = service.cloturer(1L, 12500);

        assertEquals(StatutContrat.CLOTURE, r.getStatut());
        assertEquals(12500, r.getKmRetour().intValue());
    }

    @Test
    void cloturer_kmRetourInferieur_leve400() {
        when(repository.findById(1L)).thenReturn(Optional.of(contrat()));
        assertThrows(BadRequestException.class, () -> service.cloturer(1L, 11000));
        verify(repository, never()).save(any());
    }

    @Test
    void cloturer_deuxFois_leve409() {
        Contrat c = contrat();
        c.setStatut(StatutContrat.CLOTURE);
        when(repository.findById(1L)).thenReturn(Optional.of(c));
        assertThrows(ConflictException.class, () -> service.cloturer(1L, 13000));
    }
}
