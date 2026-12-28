package com.rentify.flotte.service;

import com.rentify.flotte.domain.*;
import com.rentify.flotte.dto.*;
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
    @Mock com.rentify.flotte.event.EvenementPublisher publisher;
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
    void listerDisponibles_exclutLesVehiculesAvecUnePeriodeBloquante() {
        Vehicule libre = vehicule(StatutVehicule.DISPONIBLE);
        Vehicule bloque = vehicule(StatutVehicule.DISPONIBLE);
        bloque.setId(2L);
        when(repository.findByStatut(StatutVehicule.DISPONIBLE)).thenReturn(java.util.List.of(libre, bloque));
        when(periodeRepository.existsByVehiculeIdAndDateDebutLessThanEqualAndDateFinGreaterThanEqual(1L, fin, debut))
                .thenReturn(false);
        when(periodeRepository.existsByVehiculeIdAndDateDebutLessThanEqualAndDateFinGreaterThanEqual(2L, fin, debut))
                .thenReturn(true);

        assertEquals(java.util.List.of(libre), service.listerDisponibles(debut, fin));
    }

    @Test
    void listerDisponibles_datesInversees_leve400() {
        assertThrows(BadRequestException.class, () -> service.listerDisponibles(fin, debut));
        verifyNoInteractions(repository, periodeRepository);
    }

    @Test
    void modifierStatut_modifieUniquementLeStatut() {
        Vehicule courant = vehicule(StatutVehicule.DISPONIBLE);
        when(repository.findById(1L)).thenReturn(Optional.of(courant));
        when(repository.save(courant)).thenReturn(courant);

        Vehicule resultat = service.modifierStatut(1L, StatutVehicule.EN_MAINTENANCE);

        assertSame(courant, resultat);
        assertEquals(StatutVehicule.EN_MAINTENANCE, resultat.getStatut());
        verify(repository).save(courant);
    }

    @Test
    void modifierStatut_vehiculeAbsent_leve404() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.modifierStatut(99L, StatutVehicule.DISPONIBLE));
        verify(repository, never()).save(any());
    }

    @Test
    void modifierStatut_statutAbsent_leve400() {
        assertThrows(BadRequestException.class, () -> service.modifierStatut(1L, null));
        verifyNoInteractions(repository);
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
}
