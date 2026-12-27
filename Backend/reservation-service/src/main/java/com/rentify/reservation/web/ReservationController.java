package com.rentify.reservation.web;

import com.rentify.reservation.dto.EstimationResponse;
import com.rentify.reservation.dto.ModifierDatesRequest;
import com.rentify.reservation.dto.ReservationRequest;
import com.rentify.reservation.dto.ReservationResponse;
import com.rentify.reservation.service.ReservationService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

/** API REST du service Réservation. */
@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    private final ReservationService service;

    public ReservationController(ReservationService service) {
        this.service = service;
    }

    /** 201 créée, 400 données invalides, 409 conflit. */
    @PostMapping
    public ResponseEntity<ReservationResponse> creer(@Valid @RequestBody ReservationRequest req,
                                                     @RequestHeader(value = "X-Client-Id", required = false) Long client) {
        verifierProprietaire(client, req.clientId());
        ReservationResponse body = ReservationResponse.from(service.creer(req));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(body.id()).toUri();
        return ResponseEntity.created(location).body(body);
    }

    /** POINT D'EXCELLENCE - 200 : estimation du prix (avec remise longue durée) sans créer de réservation ; 400 dates invalides. */
    @GetMapping("/estimation")
    public EstimationResponse estimer(
            @RequestParam Long vehiculeId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate debut,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fin) {
        return service.estimer(vehiculeId, debut, fin);
    }

    /** 200 trouvée, 404 introuvable. */
    @GetMapping("/{id}")
    public ReservationResponse trouver(@PathVariable Long id,
                                       @RequestHeader(value = "X-Client-Id", required = false) Long client) {
        verifierProprietaire(client, service.trouver(id).getClientId());
        return ReservationResponse.from(service.trouver(id));
    }

    /** Liste (pratique pour les tests et le frontend). */
    @GetMapping
    public List<ReservationResponse> lister(@RequestHeader(value = "X-Client-Id", required = false) Long client) {
        return service.lister().stream()
                .filter(r -> client == null || client.equals(r.getClientId()))   // un client : ses réservations
                .map(ReservationResponse::from).toList();
    }

    /** 200 modifiée, 400 dates invalides, 409 conflit. */
    @PutMapping("/{id}")
    public ReservationResponse modifier(@PathVariable Long id, @Valid @RequestBody ModifierDatesRequest req,
                                        @RequestHeader(value = "X-Client-Id", required = false) Long client) {
        verifierProprietaire(client, service.trouver(id).getClientId());
        return ReservationResponse.from(service.modifierDates(id, req));
    }

    /** 204 annulée, 404 introuvable, 409 déjà annulée/terminée. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void annuler(@PathVariable Long id,
                        @RequestHeader(value = "X-Client-Id", required = false) Long client) {
        verifierProprietaire(client, service.trouver(id).getClientId());
        service.annuler(id);
    }

    /** Un client n'accède qu'à SES données (en-tête posé par le Gateway ; absent = personnel ou appel interne). */
    private void verifierProprietaire(Long client, Long proprietaire) {
        if (client != null && !client.equals(proprietaire)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accès refusé");
        }
    }
}