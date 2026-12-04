package tn.fst.shared.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Per-event statistics; remote values are null and degraded is true when a dependency fails. */
public record EventStatsResponse(
    Long idEvent,
    String description,
    LocalDate dateDebut,
    LocalDate dateFin,
    long dureeJours,
    Integer nbParticipants,
    Map<Tache, Long> participantsParTache,
    Integer nbLogistics,
    Integer nbLogisticsReservees,
    BigDecimal coutLogistiqueReservee,
    boolean degraded,
    List<String> warnings) {}
