export interface EventItem { idEvent:number; description:string; dateDebut:string; dateFin:string; cout:number; }
export type Tache='INVITE'|'ORGANISATEUR'|'SERVEUR'|'ANIMATEUR';
export interface Participant { idPart?:number;nom:string;prenom:string;tache:Tache;events?:EventItem[]; }
export interface Logistics { idLog?:string;description:string;reserve:boolean;prixUnit:number;quantite:number; }

export interface EventInput { idEvent?:number; description:string; dateDebut:string; dateFin:string; participantIds:number[]; logisticsIds:string[]; }

/** GET /api/event-stats and /api/event-stats/{id}; remote values are null when a dependency failed. */
export interface EventStats { idEvent:number; description:string; dateDebut:string; dateFin:string; dureeJours:number;
  nbParticipants:number|null; participantsParTache:Record<Tache,number>|null; nbLogistics:number|null;
  nbLogisticsReservees:number|null; coutLogistiqueReservee:number|null; degraded:boolean; warnings:string[]; }
/** GET /api/event-stats/summary */
export interface GlobalStats { nbEvents:number; nbEventsAVenir:number; nbParticipants:number|null; nbLogistics:number|null;
  nbLogisticsReservees:number|null; coutTotalLogistiqueReservee:number|null; degraded:boolean; warnings:string[]; }
export type BreakerState='CLOSED'|'OPEN'|'HALF_OPEN'|'FORCED_OPEN'|'DISABLED'|'METRICS_ONLY';
/** GET /api/resilience/circuitbreakers (Event Service actuator). */
export interface CircuitBreakers { circuitBreakers:Record<string,{state:BreakerState;failureRate:string;bufferedCalls:number;failedCalls:number;notPermittedCalls:number}>; }
