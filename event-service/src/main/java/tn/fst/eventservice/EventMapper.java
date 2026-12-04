package tn.fst.eventservice;

import java.util.HashSet;
import java.util.Set;
import tn.fst.shared.dto.*;

/** Converts between the JPA entity and its HTTP DTOs. */
final class EventMapper {
  private EventMapper() {}

  static EventResponse toResponse(EventEntity e) {
    return new EventResponse(
        e.id,
        e.description,
        e.dateDebut,
        e.dateFin,
        Set.copyOf(e.participantIds),
        Set.copyOf(e.logisticsIds),
        e.cout);
  }

  static void apply(EventRequest in, EventEntity e) {
    e.description = in.description().trim();
    e.dateDebut = in.dateDebut();
    e.dateFin = in.dateFin();
    e.participantIds = new HashSet<>(in.participantIds());
    e.logisticsIds = new HashSet<>(in.logisticsIds());
  }
}
