package com.rentify.flotte.service;

import com.rentify.flotte.domain.PeriodeIndisponible;
import com.rentify.flotte.event.ReservationEvent;
import com.rentify.flotte.exception.NotFoundException;
import com.rentify.flotte.repository.PeriodeIndisponibleRepository;
import com.rentify.flotte.repository.VehiculeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PeriodeIndisponibleServiceTest {

    @Mock PeriodeIndisponibleRepository repository;
    @Mock VehiculeRepository vehiculeRepository;
    @InjectMocks PeriodeIndisponibleService service;

    private ReservationEvent event(String type) {
        return new ReservationEvent(type, 22L, 4L, 7L,
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 5), Instant.parse("2026-11-29T12:00:00Z"));
    }

    @Test
    void confirmation_creePeriodeDeReservation() {
        when(vehiculeRepository.existsById(7L)).thenReturn(true);
        when(repository.findBySourceIdAndMotif(22L, "Reservation")).thenReturn(Optional.empty());
        when(repository.save(any(PeriodeIndisponible.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.appliquerEvenementReservation(event("ReservationConfirmee"));

        verify(repository).save(argThat(periode -> periode.getVehiculeId().equals(7L)
                && periode.getSourceId().equals(22L)
                && periode.getMotif().equals("Reservation")
                && periode.getDateDebut().equals(LocalDate.of(2026, 12, 1))
                && periode.getDateFin().equals(LocalDate.of(2026, 12, 5))));
    }

    @Test
    void confirmationRepete_metAJourLaMemePeriode() {
        PeriodeIndisponible existante = new PeriodeIndisponible();
        existante.setSourceId(22L);
        existante.setMotif("Reservation");
        existante.setDateFin(LocalDate.of(2026, 12, 3));
        when(vehiculeRepository.existsById(7L)).thenReturn(true);
        when(repository.findBySourceIdAndMotif(22L, "Reservation")).thenReturn(Optional.of(existante));
        when(repository.save(existante)).thenReturn(existante);

        service.appliquerEvenementReservation(event("ReservationConfirmee"));

        assertEquals(LocalDate.of(2026, 12, 5), existante.getDateFin());
        verify(repository).save(existante);
    }

    @Test
    void annulation_supprimeLaPeriodeDeReservationAssociee() {
        service.appliquerEvenementReservation(event("ReservationAnnulee"));

        verify(repository).deleteBySourceIdAndMotif(22L, "Reservation");
        verifyNoInteractions(vehiculeRepository);
    }

    @Test
    void confirmationAvecVehiculeAbsent_leve404() {
        when(vehiculeRepository.existsById(7L)).thenReturn(false);

        assertThrows(NotFoundException.class,
                () -> service.appliquerEvenementReservation(event("ReservationConfirmee")));
        verify(repository, never()).save(any());
    }
}
