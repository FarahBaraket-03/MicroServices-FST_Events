package tn.fst.participantservice;

import tn.fst.shared.dto.*;

/** Converts between the JPA entity and its HTTP DTOs. */
final class ParticipantMapper {
  private ParticipantMapper() {}

  static ParticipantResponse toResponse(Participant p) {
    return new ParticipantResponse(p.id, p.nom, p.prenom, p.tache);
  }

  static void apply(ParticipantRequest in, Participant p) {
    p.nom = in.nom().trim();
    p.prenom = in.prenom().trim();
    p.tache = in.tache();
  }
}
