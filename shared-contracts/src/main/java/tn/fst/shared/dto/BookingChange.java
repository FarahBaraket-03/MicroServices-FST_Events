package tn.fst.shared.dto;

import java.time.LocalDate;

/** Dated assignment of a logistics resource, stored in the resource planning stream. */
public record BookingChange(
    String operationId,
    Long eventId,
    String resourceId,
    LocalDate startDate,
    LocalDate endDate,
    boolean assigned) {}
