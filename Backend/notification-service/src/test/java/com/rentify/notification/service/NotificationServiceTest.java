package com.rentify.notification.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rentify.notification.client.UtilisateurClient;
import com.rentify.notification.exception.BadRequestException;
import com.rentify.notification.client.UtilisateurDto;
import com.rentify.notification.domain.*;
import com.rentify.notification.event.PaiementEvent;
import com.rentify.notification.repository.NotificationRepository;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;

import java.time.LocalDate;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** Tests unitaires de l'envoi de facture (sans RabbitMQ, sans SMTP, sans base). */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class NotificationServiceTest {

    @Mock NotificationRepository repository;
    @Mock UtilisateurClient utilisateurClient;
    @Mock JavaMailSender mailSender;

    private PaiementEvent evenement() {
        return new PaiementEvent("PaiementEnregistre", 7L, 3L, 5L, 1L, 100.0, "CARTE",
                LocalDate.of(2026, 11, 29), 250.0, 100.0, 150.0, false, null);
    }

    private NotificationService service(String destinataireForce) {
        when(repository.save(any(Notification.class))).thenAnswer(i -> i.getArgument(0));
        when(mailSender.createMimeMessage()).thenReturn(new MimeMessage(Session.getInstance(new Properties())));
        return new NotificationService(repository, utilisateurClient, mailSender, "from@rentify.tn", destinataireForce);
    }

    @Test
    void envoyerFacture_ok_emailEnvoyeAuClient() {
        NotificationService service = service("");
        when(utilisateurClient.trouver(1L)).thenReturn(new UtilisateurDto(1L, "Ben Ali", "Sami", "sami@rentify.tn"));

        Notification n = service.envoyerFacture(evenement());

        assertEquals(StatutNotification.ENVOYEE, n.getStatut());
        assertEquals("sami@rentify.tn", n.getDestinataire());
        assertTrue(n.getCorps().contains("Reste à payer"));
        verify(mailSender).send(any(MimeMessage.class));
    }

    @Test
    void envoyerFacture_modeDemo_toutVaVersLAdresseForcee() {
        NotificationService service = service("moi@gmail.com");
        when(utilisateurClient.trouver(1L)).thenReturn(new UtilisateurDto(1L, "Ben Ali", "Sami", "sami@rentify.tn"));

        assertEquals("moi@gmail.com", service.envoyerFacture(evenement()).getDestinataire());
    }

    @Test
    void envoyerFacture_smtpArrete_echecEnregistreSansException() {
        NotificationService service = service("");
        when(utilisateurClient.trouver(1L)).thenReturn(new UtilisateurDto(1L, "Ben Ali", "Sami", "sami@rentify.tn"));
        doThrow(new MailSendException("connexion refusée")).when(mailSender).send(any(MimeMessage.class));

        Notification n = service.envoyerFacture(evenement());

        assertEquals(StatutNotification.ECHEC, n.getStatut());
        assertTrue(n.getErreur().contains("SMTP"));
    }

    @Test
    void envoyerFacture_dejaEnvoyee_ignoree() {
        NotificationService service = service("");
        when(repository.existsByPaiementIdAndTypeAndStatut(7L, TypeNotification.FACTURE_PAIEMENT, StatutNotification.ENVOYEE))
                .thenReturn(true);

        assertNull(service.envoyerFacture(evenement()));
        verify(mailSender, never()).send(any(MimeMessage.class));
    }

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void evenementReservationConfirmee_emailEnvoyeAuClient() throws Exception {
        NotificationService service = service("");
        when(utilisateurClient.trouver(1L)).thenReturn(new UtilisateurDto(1L, "Ben Ali", "Sami", "sami@rentify.tn"));
        var d = mapper.readTree("{\"reservationId\":4,\"clientId\":1,\"vehiculeId\":2,"
                + "\"dateDebut\":\"2026-12-10\",\"dateFin\":\"2026-12-12\",\"montant\":100.0}");

        Notification n = service.envoyerEvenement("reservation.confirmee", d);

        assertEquals(StatutNotification.ENVOYEE, n.getStatut());
        assertEquals(TypeNotification.RESERVATION_CONFIRMEE, n.getType());
        assertEquals("sami@rentify.tn", n.getDestinataire());
        assertTrue(n.getSujet().contains("n° 4"));
        assertTrue(n.getCorps().contains("100.00 TND"));
    }

    @Test
    void evenementInscription_utiliseLEmailDeLEvenement_sansAppelUtilisateurs() throws Exception {
        NotificationService service = service("");
        var d = mapper.readTree("{\"utilisateurId\":9,\"nom\":\"Trabelsi\",\"prenom\":\"Lina\","
                + "\"email\":\"lina@rentify.tn\",\"role\":\"CLIENT\"}");

        Notification n = service.envoyerEvenement("utilisateur.inscrit", d);

        assertEquals("lina@rentify.tn", n.getDestinataire());
        assertTrue(n.getCorps().contains("Lina Trabelsi"));
        verify(utilisateurClient, never()).trouver(any());
    }

    @Test
    void evenementMaintenance_estEnvoyeAuTechnicien() throws Exception {
        NotificationService service = service("");
        when(utilisateurClient.trouver(5L)).thenReturn(new UtilisateurDto(5L, "Gharbi", "Omar", "omar@rentify.tn"));
        var d = mapper.readTree("{\"interventionId\":3,\"vehiculeId\":2,\"technicienId\":5,"
                + "\"typeIntervention\":\"VIDANGE\",\"cout\":80.5}");

        Notification n = service.envoyerEvenement("maintenance.terminee", d);

        assertEquals("omar@rentify.tn", n.getDestinataire());
        assertTrue(n.getCorps().contains("80.50 TND"));
    }

    @Test
    void evenementInconnu_leveBadRequest() throws Exception {
        NotificationService service = service("");

        assertThrows(BadRequestException.class, () -> service.envoyerEvenement("n.importe.quoi", mapper.readTree("{}")));
    }

    @Test
    void evenementDejaTraite_ignore() throws Exception {
        NotificationService service = service("");
        when(repository.existsByCleAndStatut(any(), eq(StatutNotification.ENVOYEE))).thenReturn(true);
        var d = mapper.readTree("{\"contratId\":1,\"clientId\":1,\"survenuLe\":\"2026-11-29T10:00:00Z\"}");

        assertNull(service.envoyerEvenement("contrat.cree", d));
        verify(mailSender, never()).send(any(MimeMessage.class));
    }
}
