package com.rentify.flotte.service;

import com.rentify.flotte.domain.*;
import com.rentify.flotte.dto.*;
import com.rentify.flotte.event.EvenementPublisher;
import com.rentify.flotte.exception.*;
import com.rentify.flotte.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Tests unitaires de la logique métier Flotte (sans base de données). */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class VehiculeServiceTest {

    @Mock VehiculeRepository repository;
    @Mock CategorieRepository categorieRepository;
    @Mock PeriodeIndisponibleRepository periodeRepository;
    @Mock EvenementPublisher publisher;
    @InjectMocks VehiculeService service;

    private final LocalDate debut = LocalDate.of(2026, 12, 1);
    private final LocalDate fin = LocalDate.of(2026, 12, 5);

    private Vehicule vehicule(StatutVehicule statut) {
        Vehicule v = new Vehicule();
        v.setId(1L);
        v.setCategorieId(1L);
        v.setStatut(statut);
        return v;
    }

    private Categorie categorie() {
        Categorie c = new Categorie();
        c.setId(1L);
        c.setTarifJournalier(50.0);
        return c;
    }

    @Test
    void disponibilite_vehiculeLibre_retourneVraiEtPrix() {
        when(repository.findById(1L)).thenReturn(Optional.of(vehicule(StatutVehicule.DISPONIBLE)));
        when(categorieRepository.findById(1L)).thenReturn(Optional.of(categorie()));
        when(periodeRepository.existsByVehiculeIdAndDateDebutLessThanEqualAndDateFinGreaterThanEqual(1L, fin, debut))
                .thenReturn(false);

        DisponibiliteResponse r = service.disponibilite(1L, debut, fin);

        assertTrue(r.disponible());
        assertEquals(50.0, r.prixJournalier());
    }

    @Test
    void disponibilite_periodeIndisponible_retourneFaux() {
        when(repository.findById(1L)).thenReturn(Optional.of(vehicule(StatutVehicule.DISPONIBLE)));
        when(categorieRepository.findById(1L)).thenReturn(Optional.of(categorie()));
        when(periodeRepository.existsByVehiculeIdAndDateDebutLessThanEqualAndDateFinGreaterThanEqual(1L, fin, debut))
                .thenReturn(true);

        assertFalse(service.disponibilite(1L, debut, fin).disponible());
    }

    @Test
    void disponibilite_vehiculeEnMaintenance_retourneFaux() {
        when(repository.findById(1L)).thenReturn(Optional.of(vehicule(StatutVehicule.EN_MAINTENANCE)));
        when(categorieRepository.findById(1L)).thenReturn(Optional.of(categorie()));

        assertFalse(service.disponibilite(1L, debut, fin).disponible());
    }

    @Test
    void disponibilite_datesInversees_leve400() {
        assertThrows(BadRequestException.class, () -> service.disponibilite(1L, fin, debut));
    }

    @Test
    void creer_categorieInconnue_leve404() {
        when(categorieRepository.existsById(99L)).thenReturn(false);
        VehiculeRequest req = new VehiculeRequest("123 TUN 1", "Renault", "Clio", 1000, 99L, null);

        assertThrows(NotFoundException.class, () -> service.creer(req));
        verify(repository, never()).save(any());
    }

    @Test
    void creer_immatriculationDejaUtilisee_leve409() {
        when(categorieRepository.existsById(1L)).thenReturn(true);
        when(repository.existsByImmatriculationIgnoreCase("123 TUN 1")).thenReturn(true);
        VehiculeRequest req = new VehiculeRequest("123 TUN 1", "Renault", "Clio", 1000, 1L, null);

        assertThrows(ConflictException.class, () -> service.creer(req));
    }

    @Test
    void rechercherDisponibles_calculeLePrixTotalSurLaPeriode() {
        // 2026-12-01 -> 2026-12-05 = 4 jours (fin - début, comme Réservation), tarif 50 => 200
        Vehicule v = vehicule(StatutVehicule.DISPONIBLE);
        v.setImmatriculation("123 TUN 4567");
        when(categorieRepository.findAll()).thenReturn(List.of(categorie()));
        when(repository.rechercherDisponibles(debut, fin, null)).thenReturn(List.of(v));

        List<VehiculeDisponibleResponse> r = service.rechercherDisponibles(debut, fin, null);

        assertEquals(1, r.size());
        assertEquals(4, r.get(0).nombreJours());
        assertEquals(200.0, r.get(0).prixTotal());
    }

    @Test
    void rechercherDisponibles_datesInvalides_leveBadRequest() {
        assertThrows(BadRequestException.class, () -> service.rechercherDisponibles(fin, debut, null));
    }
}
