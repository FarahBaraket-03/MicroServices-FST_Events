package tn.fst.shared.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

/** Event as stored by event-service. */
public record EventResponse(
    Long idEvent,
    String description,
    LocalDate dateDebut,
    LocalDate dateFin,
    Set<Long> participantIds,
    Set<String> logisticsIds,
    BigDecimal cout) {}
