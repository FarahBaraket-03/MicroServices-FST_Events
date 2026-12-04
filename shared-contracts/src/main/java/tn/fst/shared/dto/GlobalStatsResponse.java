package tn.fst.shared.dto;

import java.math.BigDecimal;
import java.util.List;

/** Statistics across all events. */
public record GlobalStatsResponse(
    long nbEvents,
    long nbEventsAVenir,
    Long nbParticipants,
    Long nbLogistics,
    Long nbLogisticsReservees,
    BigDecimal coutTotalLogistiqueReservee,
    boolean degraded,
    List<String> warnings) {}
