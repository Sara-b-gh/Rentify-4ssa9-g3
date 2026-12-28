// Modèles TypeScript : ils reprennent les réponses JSON des microservices.

export interface Categorie { id: number; nom: string; tarifJournalier: number; }

export interface Vehicule {
  id: number; categorieId: number; immatriculation: string; kilometrage: number;
  marque: string; modele: string; statut: string;
}

/** Réponse de Flotte : GET /api/vehicules/disponibles (point d'excellence Flotte). */
export interface VehiculeDisponible {
  id: number; immatriculation: string; marque: string; modele: string; kilometrage: number;
  categorieId: number; categorie: string | null; prixJournalier: number; nombreJours: number; prixTotal: number;
}

export interface Reservation {
  id: number; clientId: number; vehiculeId: number; dateDebut: string; dateFin: string;
  montantEstime: number; statut: string;
}

/** Réponse de Réservation : GET /api/reservations/estimation (point d'excellence Réservation). */
export interface Estimation {
  jours: number; prixJournalier: number; montantBrut: number; remisePourcent: number;
  remise: number; montantNet: number; disponible: boolean;
}

export interface Contrat {
  id: number; reservationId: number; clientId: number; vehiculeId: number; dateDebut: string;
  dateFin: string; kmDepart: number; kmRetour: number | null; statut: string;
  dateRetour?: string | null; fraisRetard?: number | null;
}

export interface Facture {
  id: number; contratId: number; clientId: number; montantTotal: number; dateEmission: string; statut: string;
}

/** Point d'excellence Facturation : GET /api/factures/resume. */
export interface ResumeFinancier {
  nombreFactures: number; totalFacture: number; totalEncaisse: number; totalImpaye: number; facturesImpayees: number;
}

export interface Reste { factureId: number; montantTotal: number; totalPaye: number; reste: number; }

export interface Paiement { id: number; factureId: number; montant: number; mode: string; datePaiement: string; }

export interface Notification {
  id: number; type: string; clientId: number | null; destinataire: string | null; sujet: string;
  statut: string; erreur: string | null; dateEnvoi: string;
}

export interface Utilisateur { id: number; nom: string; prenom: string; email: string; role: string; }

export interface Infraction {
  id: number; immatriculation: string; dateHeure: string; lieu: string; montant: number; statut: string;
}

export interface Identification { id: number; infractionId: number; contratId: number; conducteurId: number; }

export interface Intervention {
  id: number; vehiculeId: number; technicienId: number; type: string;
  dateDebut: string; dateFin: string; cout: number | null; statut: string;
}

/** Données saisies dans les formulaires (sans id ni champs calculés). */
export type InfractionSaisie = Omit<Infraction, 'id' | 'statut'>;
export type InterventionSaisie = Omit<Intervention, 'id' | 'cout' | 'statut'>;

/** Point d'excellence Infractions : GET /api/infractions/statistiques. */
export interface StatsInfractions {
  total: number; montantTotal: number; montantMoyen: number;
  parStatut: Record<string, number>; parLieu: Record<string, number>; vehiculeLePlusVerbalise: string | null;
}

/** Point d'excellence Maintenance : GET /api/interventions/statistiques. */
export interface StatsMaintenance {
  total: number; parStatut: Record<string, number>; coutTotal: number; coutMoyen: number;
  coutParVehicule: Record<string, number>; vehiculeLePlusCouteux: number | null;
}
