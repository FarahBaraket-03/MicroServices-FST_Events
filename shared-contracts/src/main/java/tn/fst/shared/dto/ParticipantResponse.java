package tn.fst.shared.dto;

/** Participant as returned by participant-service and read by event-service. */
public record ParticipantResponse(Long idPart, String nom, String prenom, Tache tache) {}
