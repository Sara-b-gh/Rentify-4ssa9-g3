package com.rentify.infractions.service;

import com.rentify.infractions.client.*;
import com.rentify.infractions.domain.*;
import com.rentify.infractions.dto.*;
import com.rentify.infractions.exception.*;
import com.rentify.infractions.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Tests unitaires des infractions (services Flotte et Contrats simulés par des mocks). */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class InfractionServiceTest {

    @Mock InfractionRepository repository;
    @Mock FlotteClient flotteClient;
    @Mock ContratClient contratClient;
    @Mock IdentificationConducteurRepository identificationRepository;
    @Mock com.rentify.infractions.event.EvenementPublisher publisher;
    @InjectMocks InfractionService service;

    private final LocalDateTime date = LocalDateTime.of(2026, 12, 3, 14, 30);

    private Infraction infraction() {
        Infraction i = new Infraction();
        i.setId(1L);
        i.setImmatriculation("123 TUN 1");
        i.setDateHeure(date);
        i.setStatut(StatutInfraction.NOUVELLE);
        return i;
    }

    private void remotesOk(boolean avecPrincipal) {
        when(flotteClient.parImmatriculation("123 TUN 1")).thenReturn(new VehiculeDto(5L, "123 TUN 1", "DISPONIBLE"));
        when(contratClient.actif(5L, date)).thenReturn(new ContratDto(7L, 9L, 5L));
        when(contratClient.conducteurs(7L)).thenReturn(List.of(
                new ConducteurDto(1L, 10L, false),
                new ConducteurDto(2L, 11L, avecPrincipal)));
        when(repository.save(any(Infraction.class))).thenAnswer(i -> i.getArgument(0));
        when(identificationRepository.save(any(IdentificationConducteur.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void identifier_ok_trouveLeConducteurPrincipalDuContrat() {
        Infraction i = infraction();
        when(repository.findById(1L)).thenReturn(Optional.of(i));
        remotesOk(true);

        IdentificationConducteur r = service.identifier(1L);

        assertEquals(7L, r.getContratId().longValue());
        assertEquals(11L, r.getConducteurId().longValue());
        assertEquals(StatutInfraction.IDENTIFIEE, i.getStatut());
    }

    @Test
    void identifier_dejaIdentifiee_leve409() {
        when(repository.findById(1L)).thenReturn(Optional.of(infraction()));
        when(identificationRepository.existsByInfractionId(1L)).thenReturn(true);

        assertThrows(ConflictException.class, () -> service.identifier(1L));
        verifyNoInteractions(flotteClient);
    }

    @Test
    void identifier_aucunConducteurPrincipal_leve404() {
        when(repository.findById(1L)).thenReturn(Optional.of(infraction()));
        remotesOk(false);

        assertThrows(NotFoundException.class, () -> service.identifier(1L));
        verify(identificationRepository, never()).save(any());
    }

    @Test
    void creer_ok_verifieLeVehiculeDansFlotte() {
        when(flotteClient.parImmatriculation("123 TUN 1")).thenReturn(new VehiculeDto(5L, "123 TUN 1", "DISPONIBLE"));
        when(repository.save(any(Infraction.class))).thenAnswer(i -> i.getArgument(0));

        Infraction r = service.creer(new InfractionRequest("123 TUN 1", date, "Tunis", 60.0));

        assertEquals(StatutInfraction.NOUVELLE, r.getStatut());
        verify(flotteClient).parImmatriculation("123 TUN 1");
    }

    @Test
    void statistiques_calculeTotalMoyenneEtVehiculeLePlusVerbalise() {
        Infraction a = new Infraction();
        a.setImmatriculation("123 TUN 4567"); a.setLieu("Tunis"); a.setMontant(60.0);
        Infraction b = new Infraction();
        b.setImmatriculation("123 TUN 4567"); b.setLieu("Sousse"); b.setMontant(40.0);
        Infraction c = new Infraction();
        c.setImmatriculation("200 TUN 1"); c.setLieu("Tunis"); c.setMontant(50.0);
        when(repository.findAll()).thenReturn(java.util.List.of(a, b, c));

        StatistiquesInfractionsResponse s = service.statistiques();

        assertEquals(3, s.total());
        assertEquals(150.0, s.montantTotal());
        assertEquals(50.0, s.montantMoyen());
        assertEquals(2L, s.parLieu().get("Tunis"));
        assertEquals("123 TUN 4567", s.vehiculeLePlusVerbalise());
    }
}
